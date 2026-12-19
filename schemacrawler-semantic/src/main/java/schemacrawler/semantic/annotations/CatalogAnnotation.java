/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import java.util.function.Function;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseInfo;

/** Annotations of the catalog node. */
public enum CatalogAnnotation implements SemanticAnnotation<Catalog> {
  productName(catalog -> productInfo(catalog, true)),
  productVersion(catalog -> productInfo(catalog, false));

  private static Object productInfo(final Catalog catalog, final boolean name) {
    final DatabaseInfo databaseInfo = catalog.getDatabaseInfo();
    if (databaseInfo == null) {
      return null;
    }
    return name ? databaseInfo.getProductName() : databaseInfo.getProductVersion();
  }

  private final Function<Catalog, Object> extractor;

  CatalogAnnotation() {
    this(null);
  }

  CatalogAnnotation(final Function<Catalog, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Catalog, Object> extractor() {
    return extractor;
  }
}
