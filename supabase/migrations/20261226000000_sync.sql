-- The copy of a user's data that all of their phones share. docs/adr/0017-sync.md explains it.

-- Counts the pushes of a user. A push locks this row, so two phones can't push at the same time.
create table public.sync_head (
    user_id uuid primary key references auth.users (id) on delete cascade,
    revision bigint not null default 0
);

create table public.sync_row (
    user_id uuid not null references auth.users (id) on delete cascade,
    kind text not null check (kind ~ '^[a-z_]{1,40}$'),
    id text not null check (length(id) between 1 and 100),
    -- The push that wrote this row last
    revision bigint not null,
    body jsonb not null check (jsonb_typeof(body) = 'object' and octet_length(body::text) <= 200000),
    primary key (user_id, kind, id)
);

-- For the pull: everything after the revision that the phone knows
create index idx_sync_row_revision on public.sync_row (user_id, revision);

alter table public.sync_head enable row level security;
alter table public.sync_row enable row level security;

create policy "Own head" on public.sync_head for all to authenticated
    using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

create policy "Own rows" on public.sync_row for all to authenticated
    using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- Supabase gives new tables and functions to everybody, signed in or not.
revoke all on public.sync_head, public.sync_row from public, anon, authenticated;
grant select, insert, update on public.sync_head, public.sync_row to authenticated;

-- Saves all changes or none, and returns the new revision. Returns null when another phone was
-- faster, which means that the caller has to pull first.
create function public.sync_push(known_revision bigint, changes jsonb) returns bigint
language plpgsql
security invoker
set search_path = ''
as $$
declare
    me constant uuid := auth.uid();
    next_revision bigint;
begin
    if me is null then
        raise exception 'Not signed in' using errcode = '42501';
    end if;
    -- The pull reads 1000 rows at a time, and one push has to fit into that.
    if jsonb_typeof(changes) is distinct from 'array' or jsonb_array_length(changes) not between 1 and 500 then
        raise exception 'A push has 1 to 500 changes' using errcode = '22023';
    end if;

    insert into public.sync_head (user_id) values (me) on conflict (user_id) do nothing;

    update public.sync_head set revision = revision + 1
    where user_id = me and revision = known_revision
    returning revision into next_revision;

    if next_revision is null then
        return null;
    end if;

    insert into public.sync_row (user_id, kind, id, revision, body)
    select me, change.kind, change.id, next_revision, change.body
    from jsonb_to_recordset(changes) as change (kind text, id text, body jsonb)
    on conflict (user_id, kind, id) do update
    set revision = excluded.revision, body = excluded.body;

    return next_revision;
end;
$$;

-- Removes the login and, through the foreign keys, everything above. It runs with the rights of its
-- owner, because no user may touch auth.users.
create function public.delete_account() returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    if auth.uid() is null then
        raise exception 'Not signed in' using errcode = '42501';
    end if;
    delete from auth.users where id = auth.uid();
end;
$$;

-- A free project pauses when nobody asks the database anything for a week.
create function public.ping() returns timestamptz
language sql
security invoker
set search_path = ''
as $$ select now(); $$;

revoke all on function public.sync_push(bigint, jsonb) from public, anon, authenticated;
revoke all on function public.delete_account() from public, anon, authenticated;
revoke all on function public.ping() from public, anon, authenticated;
grant execute on function public.sync_push(bigint, jsonb) to authenticated;
grant execute on function public.delete_account() to authenticated;
grant execute on function public.ping() to anon;
