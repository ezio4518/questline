-- Every check raises when it fails, and psql then stops with an error.
insert into auth.users values
    ('00000000-0000-0000-0000-00000000000a'),
    ('00000000-0000-0000-0000-00000000000b');

create function pg_temp.sign_in(who text) returns void language plpgsql as $$
begin
    perform set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-00000000000' || who, false);
end;
$$;

create function pg_temp.check_that(what text, holds boolean) returns void language plpgsql as $$
begin
    if holds is distinct from true then raise exception 'FAILED: %', what; end if;
    raise notice 'ok: %', what;
end;
$$;

create function pg_temp.fails_with(what text, code text, command text) returns void language plpgsql as $$
begin
    execute command;
    raise exception 'FAILED: % (nothing was refused)', what using errcode = 'QL001';
exception
    when sqlstate 'QL001' then raise;
    when others then perform pg_temp.check_that(what || ', got ' || sqlstate, sqlstate = code);
end;
$$;

create function pg_temp.one(id text, title text) returns jsonb language sql as $$
    select jsonb_build_array(jsonb_build_object(
        'kind', 'task', 'id', id, 'body', jsonb_build_object('title', title)))
$$;

grant execute on all functions in schema pg_temp to public;

set role authenticated;
select pg_temp.sign_in('a');

select pg_temp.check_that('the first push is revision 1', public.sync_push(0, pg_temp.one('t1', 'Visa')) = 1);
select pg_temp.check_that('the next one is revision 2', public.sync_push(1, pg_temp.one('t2', 'Gym')) = 2);
select pg_temp.check_that('a phone that is behind is told so', public.sync_push(1, pg_temp.one('t1', 'Old')) is null);
select pg_temp.check_that('and changes nothing',
    (select body ->> 'title' from public.sync_row where id = 't1') = 'Visa');
select pg_temp.check_that('a pull gets only what is new',
    (select array_agg(id) from public.sync_row where revision > 1) = array['t2']);
select pg_temp.check_that('a second push of a row works', public.sync_push(2, pg_temp.one('t1', 'Send visa')) = 3);
select pg_temp.check_that('and moves it to the new revision',
    (select revision from public.sync_row where id = 't1') = 3);

select pg_temp.fails_with('an empty push', '22023', $$select public.sync_push(3, '[]')$$);
select pg_temp.fails_with('no list', '22023', $$select public.sync_push(3, '{}')$$);
select pg_temp.fails_with('no changes at all', '22023', $$select public.sync_push(3, null)$$);
select pg_temp.fails_with('more than 500 changes', '22023', $$select public.sync_push(3,
    (select jsonb_agg(jsonb_build_object('kind', 'task', 'id', n::text, 'body', '{}'::jsonb)) from generate_series(1, 501) n))$$);
select pg_temp.fails_with('a row that is too big', '23514',
    $$select public.sync_push(3, pg_temp.one('t3', repeat('x', 200001)))$$);
select pg_temp.fails_with('one wrong row among good ones', '23502', $$select public.sync_push(3,
    pg_temp.one('t4', 'Good') || '[{"kind": "task", "id": "t5"}]')$$);
select pg_temp.check_that('saves none of them, and counts no revision',
    not exists (select from public.sync_row where id = 't4')
    and (select revision from public.sync_head) = 3);

select pg_temp.sign_in('b');
select pg_temp.check_that('another user sees no rows', not exists (select from public.sync_row));
select pg_temp.check_that('and no head', not exists (select from public.sync_head));
select pg_temp.check_that('has an own count, and may use the same id',
    public.sync_push(0, pg_temp.one('t1', 'Mine')) = 1);
select pg_temp.fails_with('a row in the name of somebody else', '42501', $$insert into public.sync_row
    values ('00000000-0000-0000-0000-00000000000a', 'task', 'x', 9, '{}')$$);
update public.sync_row set body = '{"title": "Changed by b"}' where true;
select pg_temp.fails_with('a delete by hand', '42501', $$delete from public.sync_row$$);
select pg_temp.fails_with('a truncate, which row security does not see', '42501', $$truncate public.sync_row$$);

select pg_temp.sign_in('a');
select pg_temp.check_that('nobody can change the rows of somebody else',
    (select body ->> 'title' from public.sync_row where id = 't1') = 'Send visa');

select set_config('request.jwt.claim.sub', '', false);
select pg_temp.fails_with('a push without a user', '42501', $$select public.sync_push(0, '[]')$$);
select pg_temp.fails_with('delete_account without a user', '42501', $$select public.delete_account()$$);

set role anon;
select pg_temp.fails_with('reading while signed out', '42501', $$select * from public.sync_row$$);
select pg_temp.fails_with('pushing while signed out', '42501', $$select public.sync_push(0, '[]')$$);
select pg_temp.fails_with('deleting while signed out', '42501', $$select public.delete_account()$$);
select pg_temp.check_that('the ping works while signed out', public.ping() is not null);

set role authenticated;
select pg_temp.sign_in('a');
select public.delete_account();
reset role;
select pg_temp.check_that('delete_account removes the login, the rows and the head',
    not exists (select from auth.users where id::text like '%a')
    and not exists (select from public.sync_row where user_id::text like '%a')
    and not exists (select from public.sync_head where user_id::text like '%a'));
select pg_temp.check_that('and nothing of anybody else',
    (select body ->> 'title' from public.sync_row) = 'Changed by b');
