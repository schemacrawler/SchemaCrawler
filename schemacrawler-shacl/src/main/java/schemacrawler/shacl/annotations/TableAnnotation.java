/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.Table;

/**
 * Annotations of a table or view. The links to its CHECK constraints and triggers have no
 * extractor.
 */
public enum TableAnnotation implements ShaclAnnotation<Table> {
  tableType(table -> table.getTableType().isView() ? "view" : "table"),
  checkConstraint(),
  trigger();

  private final Function<Table, Object> extractor;

  TableAnnotation() {
    this(null);
  }

  TableAnnotation(final Function<Table, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Table, Object> extractor() {
    return extractor;
  }
}
