/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.datatype;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schema.JavaSqlType;
import us.fatehi.utility.UtilityMarker;

/** Reads the type of a column, without loading Jena. */
@UtilityMarker
public final class ColumnTypes {

  /** The {@code java.sql.Types} number of the column, or the unknown type number. */
  public static int javaSqlType(final Column column) {
    requireNonNull(column, "No column provided");
    final ColumnDataType dataType = column.getColumnDataType();
    if (dataType == null) {
      return JavaSqlType.UNKNOWN.getVendorTypeNumber();
    }
    return dataType.getJavaSqlType().getVendorTypeNumber();
  }

  /** The database's name for the type of the column, or an empty string. */
  public static String vendorTypeName(final Column column) {
    requireNonNull(column, "No column provided");
    final ColumnDataType dataType = column.getColumnDataType();
    if (dataType == null || isBlank(dataType.getName())) {
      return "";
    }
    return dataType.getName();
  }

  private ColumnTypes() {
    // Prevent instantiation
  }
}
