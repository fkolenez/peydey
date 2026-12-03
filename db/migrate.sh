#!/bin/sh
set -eu

query() {
    mysql --host=db --user=root --database=peydey --default-character-set=utf8mb4 --batch --skip-column-names "$@"
}

query -e 'CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(128) PRIMARY KEY,
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB'

for file in /migrations/*.sql; do
    version=$(basename "$file" .sql)
    applied=$(query -e "SELECT COUNT(*) FROM schema_migrations WHERE version = '$version'")
    if [ "$applied" = 0 ]; then
        echo "Aplicando $version"
        sql=$(cat "$file")
        query <<SQL
START TRANSACTION;
$sql
INSERT INTO schema_migrations (version) VALUES ('$version');
COMMIT;
SQL
    fi
done
echo 'Migrations concluídas.'
