/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.Catalog;

/** Annotations of the catalog header. */
public enum HeaderAnnotation implements ShaclAnnotation<Catalog> {
  productName(
      catalog ->
          catalog.getDatabaseInfo() == null ? null : catalog.getDatabaseInfo().getProductName()),
  productVersion(
      catalog ->
          catalog.getDatabaseInfo() == null ? null : catalog.getDatabaseInfo().getProductVersion());

  private final Function<Catalog, Object> extractor;

  HeaderAnnotation() {
    this(null);
  }

  HeaderAnnotation(final Function<Catalog, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Catalog, Object> extractor() {
    return extractor;
  }
}
