#!/bin/sh
# Calls ping() of supabase/migrations with the address and the public key that the app has.
set -eu
server="$(dirname "$0")/../androidApp/src/main/java/io/github/ezio4518/questline/Server.kt"
url=$(sed -n 's/.*url = "\(.*\)".*/\1/p' "$server")
key=$(sed -n 's/.*key = "\(.*\)".*/\1/p' "$server")
[ -n "$url" ] && [ -n "$key" ] || { echo "No address or key in $server" >&2; exit 1; }

curl --fail-with-body --silent --show-error --max-time 30 --retry 5 --retry-all-errors \
  --request POST "$url/rest/v1/rpc/ping" \
  --header "apikey: $key" --header "Content-Type: application/json" --data '{}'
echo
