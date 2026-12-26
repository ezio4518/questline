#!/bin/bash
# Runs the migrations and their tests on an empty Postgres. PGHOST and PGUSER say which one.
set -euo pipefail
cd "$(dirname "$0")/.."
files=(-f tests/supabase_stub.sql)
for migration in migrations/*.sql; do files+=(-f "$migration"); done
psql -d "${PGDATABASE:-postgres}" -v ON_ERROR_STOP=1 -q -At "${files[@]}" -f tests/sync_test.sql
