/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import java.util.function.Function;
import schemacrawler.schema.Column;
import schemacrawler.schema.JavaSqlTypeGroup;
import schemacrawler.semantic.datatype.ColumnTypes;
import schemacrawler.semantic.datatype.XsdType;

/** Annotations of a column. */
public enum ColumnAnnotation implements SemanticAnnotation<Column> {
  dataType(ColumnTypes::vendorTypeName),
  nullable(Column::isNullable),
  autoIncremented(Column::isAutoIncremented),
  isSignificant(Column::isSignificant),
  precision(ColumnAnnotation::precision),
  scale(ColumnAnnotation::scale);

  private static Object precision(final Column column) {
    final int type = ColumnTypes.javaSqlType(column);
    if (JavaSqlTypeGroup.valueOf(type) == JavaSqlTypeGroup.real && column.getSize() > 0) {
      return column.getSize();
    }
    return null;
  }

  private static Object scale(final Column column) {
    final int type = ColumnTypes.javaSqlType(column);
    if (precision(column) != null
        && XsdType.valueOf(type) == XsdType.decimal
        && column.getDecimalDigits() >= 0) {
      return column.getDecimalDigits();
    }
    return null;
  }

  private final Function<Column, Object> extractor;

  ColumnAnnotation() {
    this(null);
  }

  ColumnAnnotation(final Function<Column, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Column, Object> extractor() {
    return extractor;
  }
}
