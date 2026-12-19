/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.List;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import us.fatehi.utility.UtilityMarker;

/** Finds the schemas that the catalog node and the shapes describe. */
@UtilityMarker
final class CatalogSchemas {

  /**
   * Lists the schemas that have tables in the catalog. A schema that has no table in the catalog,
   * such as one that a projection emptied, is left out.
   *
   * @param catalog Catalog or catalog projection
   * @return Schemas that have tables, in the order of the catalog
   */
  static List<Schema> schemasWithTables(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    return catalog.getSchemas().stream().filter(catalog::hasTables).toList();
  }

  private CatalogSchemas() {
    // Prevent instantiation
  }
}
