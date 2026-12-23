-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

SELECT
  CURRENT_DATABASE()::INFORMATION_SCHEMA.SQL_IDENTIFIER AS TYPE_CATALOG,
  n.nspname AS TYPE_SCHEMA,
  t.typname AS TYPE_NAME,
  e.enumlabel AS ENUM_LABEL
FROM
  pg_enum e
  INNER JOIN pg_type t
    ON e.enumtypid = t.oid
  INNER JOIN pg_catalog.pg_namespace n
    ON n.oid = t.typnamespace
  INNER JOIN pg_attribute a
    ON a.atttypid = t.oid
  INNER JOIN pg_class c
    ON c.oid = a.attrelid
  INNER JOIN pg_catalog.pg_namespace table_schema
    ON table_schema.oid = c.relnamespace
WHERE
  table_schema.nspname = ?
  AND c.relname = ?
  AND a.attname = ?
  AND a.attnum > 0
  AND NOT a.attisdropped
  AND t.typname = ?
ORDER BY
  e.enumsortorder
