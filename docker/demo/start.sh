#!/bin/sh
set -eu
run_sql() {
  mysql --default-character-set=utf8mb4 -h mysql -u "$MYSQL_USER" -N -B atelier "$@"
}
run_sql < /schema/02-community.sql
run_sql < /schema/03-genre.sql
run_sql < /schema/04-market.sql
run_sql < /schema/05-trade.sql
run_sql < /schema/06-trade-refund.sql
run_sql < /schema/07-chat.sql
[ "$DEMO_ENABLED" = true ] || exit 0
run_sql -e "CREATE TABLE IF NOT EXISTS atelier_demo_version (version VARCHAR(64) PRIMARY KEY, installed_at DATETIME NOT NULL)"
active=$(mktemp)
trap 'rm -f "$active"' EXIT
installed=$(run_sql -e "SELECT COUNT(*) FROM atelier_demo_version WHERE version='catalog-v2'")
if [ "$installed" = 1 ]; then
  run_sql -e "SELECT stored_path FROM upload_file WHERE target_type='GENERAL_POST_IMAGE'
              UNION SELECT profile_image_path FROM member WHERE profile_image_path IS NOT NULL" > "$active"
fi

# Stage files before committing rows. Retry partial copies, never restore detached files.
while read -r source target size; do
  if [ "$installed" = 1 ] && ! grep -Fxq "$target" "$active"; then continue; fi
  if [ ! -f "/uploads/$target" ] || [ "$(wc -c < "/uploads/$target")" -ne "$size" ]; then
    cp "/demo/images/webp/$source" "/uploads/$target.part"
    test "$(wc -c < "/uploads/$target.part")" -eq "$size"
    mv "/uploads/$target.part" "/uploads/$target"
  fi
done < /demo/images.txt

if [ "$installed" = 0 ]; then
  # Batch mode aborts on the first error. The version marker rolls back with all rows.
  cat /demo/catalog.sql /examples/community.sql /demo/seed/*.sql > "$active"
  echo 'COMMIT;' >> "$active"
  run_sql < "$active"
fi
installed=$(run_sql -e "SELECT COUNT(*) FROM atelier_demo_version WHERE version='catalog-v3'")
if [ "$installed" = 1 ]; then
  run_sql -e "SELECT stored_path FROM upload_file WHERE stored_path LIKE 'catalog-v3-%'" > "$active"
fi
while read -r source target size; do
  if [ "$installed" = 1 ] && ! grep -Fxq "$target" "$active"; then continue; fi
  if [ ! -f "/uploads/$target" ] || [ "$(wc -c < "/uploads/$target")" -ne "$size" ]; then
    cp "/demo/images/webp/$source" "/uploads/$target.part"
    test "$(wc -c < "/uploads/$target.part")" -eq "$size"
    mv "/uploads/$target.part" "/uploads/$target"
  fi
done < /demo/images-v3.txt
if [ "$installed" = 0 ]; then
  run_sql < /demo/market-v3.sql
fi
echo "Atelier catalog-v3 ready"
if [ "$(run_sql -e "SELECT COUNT(*) FROM atelier_demo_version WHERE version='contest-v4'")" = 0 ]; then
  run_sql < /demo/contest-v4.sql
fi
echo "Atelier contest-v4 ready"
if [ "$(run_sql -e "SELECT COUNT(*) FROM atelier_demo_version WHERE version='studio-v5'")" = 0 ]; then
  run_sql < /demo/studio-v5.sql
fi
echo "Atelier studio-v5 ready"
