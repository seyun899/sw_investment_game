#!/bin/bash
set -e

for file in /docker-entrypoint-initdb.d/schema/*.sql; do
    [ -f "$file" ] || continue
    mysql -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < "$file"
done

for file in /docker-entrypoint-initdb.d/seed/*.sql; do
    [ -f "$file" ] || continue
    mysql -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < "$file"
done

for file in /docker-entrypoint-initdb.d/views/*.sql; do
    [ -f "$file" ] || continue
    mysql -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < "$file"
done

for file in /docker-entrypoint-initdb.d/users/*.sql; do
    [ -f "$file" ] || continue
    mysql -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < "$file"
done
