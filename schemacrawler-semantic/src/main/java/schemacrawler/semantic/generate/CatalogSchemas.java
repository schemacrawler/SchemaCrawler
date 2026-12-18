/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

/** Finds the schemas that the catalog node and the shapes describe. */
final class CatalogSchemas {

  /**
   * Lists the schemas that have tables in the catalog, without reading the tables of each schema
   * into a map. A schema that has no table in the catalog, such as one that a projection emptied,
   * is left out.
   *
   * @param catalog Catalog or catalog projection
   * @return Schemas that have tables, in the order of the catalog
   */
  static List<Schema> schemasWithTables(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    return catalog.getSchemas().stream().filter(schema -> catalog.hasTables(schema)).toList();
  }

  /**
   * Lists the tables of each schema that has tables in the catalog. A schema that has no table in
   * the catalog, such as one that a projection emptied, is left out.
   *
   * @param catalog Catalog or catalog projection
   * @return Tables of each schema, in the order of the catalog
   */
  static Map<Schema, Collection<Table>> tablesBySchema(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    final Map<Schema, Collection<Table>> tablesBySchema = new LinkedHashMap<>();
    for (final Schema schema : catalog.getSchemas()) {
      final Collection<Table> tables = catalog.getTables(schema);
      if (!tables.isEmpty()) {
        tablesBySchema.put(schema, tables);
      }
    }
    return tablesBySchema;
  }

  private CatalogSchemas() {
    // Prevent instantiation
  }
}
