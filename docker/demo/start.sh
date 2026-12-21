#!/bin/sh
set -eu
run_sql() {
  mysql --default-character-set=utf8mb4 -h mysql -u "$MYSQL_USER" -N -B atelier "$@"
}
run_sql < /schema/02-community.sql
[ "$DEMO_ENABLED" = true ] || exit 0
run_sql -e "CREATE TABLE IF NOT EXISTS atelier_demo_version (version VARCHAR(64) PRIMARY KEY, installed_at DATETIME NOT NULL)"
if [ "$(run_sql -e "SELECT count(*) FROM atelier_demo_version WHERE version='catalog-v1'")" = 0 ]; then
  run_sql < /examples/community.sql
  run_sql < /demo/catalog.sql
fi
while read -r source target || [ -n "$source" ]; do
  [ -f "/uploads/$target" ] || cp "/demo/images/$source" "/uploads/$target"
done < /demo/images.txt
echo "Atelier demo data ready"
