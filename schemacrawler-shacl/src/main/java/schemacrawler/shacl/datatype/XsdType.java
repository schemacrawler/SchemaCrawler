/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.datatype;

import static java.sql.Types.BLOB;
import static java.sql.Types.DATE;
import static java.sql.Types.DECIMAL;
import static java.sql.Types.DOUBLE;
import static java.sql.Types.FLOAT;
import static java.sql.Types.NUMERIC;
import static java.sql.Types.REAL;
import static java.sql.Types.TIME;
import static java.sql.Types.TIMESTAMP;
import static java.sql.Types.TIMESTAMP_WITH_TIMEZONE;
import static java.sql.Types.TIME_WITH_TIMEZONE;

import java.util.HashMap;
import java.util.Map;
import schemacrawler.schema.JavaSqlTypeGroup;

/**
 * The XSD datatypes that columns are mapped to, following the natural mapping of the RDB Direct
 * Mapping. Like {@link JavaSqlTypeGroup}, it maps a {@link java.sql.Types} constant to a value with
 * {@link #valueOf(int)}.
 *
 * <p>Use {@link #localName()} for the name of the datatype in the XSD namespace: it is the same as
 * {@link #name()}, except for {@code boolean} and {@code double}, which are Java keywords and so
 * are named {@code boolean_} and {@code double_}. This enum holds no Jena types.
 */
public enum XsdType {
  string,
  integer,
  decimal,
  double_,
  boolean_,
  date,
  time,
  dateTime,
  hexBinary;

  /** The XSD namespace. */
  public static final String NAMESPACE = "http://www.w3.org/2001/XMLSchema#";

  private static final Map<Integer, XsdType> TYPE_MAP = new HashMap<>();

  static {
    // The groups of JavaSqlTypeGroup that have one XSD datatype are handled in
    // valueOf. These are
    // the types inside the groups that mix several datatypes, which are told apart
    // here.
    register(decimal, DECIMAL, NUMERIC);
    register(double_, DOUBLE, FLOAT, REAL);
    register(date, DATE);
    register(time, TIME, TIME_WITH_TIMEZONE);
    register(dateTime, TIMESTAMP, TIMESTAMP_WITH_TIMEZONE);
    register(hexBinary, BLOB);
  }

  /**
   * Checks if a JDBC type is a character type, which gets {@code sh:maxLength}.
   *
   * @param javaSqlType Value of a {@link java.sql.Types} constant
   * @return True for CHAR, VARCHAR, LONGVARCHAR, NCHAR, NVARCHAR and LONGNVARCHAR
   */
  public static boolean isCharacterType(final int javaSqlType) {
    return JavaSqlTypeGroup.valueOf(javaSqlType) == JavaSqlTypeGroup.character;
  }

  /**
   * Checks if a JDBC type has no mapping of its own and falls back to {@code xsd:string}, without
   * being a character type.
   *
   * @param javaSqlType Value of a {@link java.sql.Types} constant
   * @return True if the type falls back to {@code xsd:string} but is not a character type
   */
  public static boolean isFallback(final int javaSqlType) {
    return valueOf(javaSqlType) == string && !isCharacterType(javaSqlType);
  }

  /**
   * Maps a JDBC type to an XSD datatype.
   *
   * @param javaSqlType Value of a {@link java.sql.Types} constant
   * @return XSD datatype, {@link #string} for a type that has no better mapping
   */
  public static XsdType valueOf(final int javaSqlType) {
    final XsdType xsdType = TYPE_MAP.get(javaSqlType);
    if (xsdType != null) {
      return xsdType;
    }
    return switch (JavaSqlTypeGroup.valueOf(javaSqlType)) {
      case integer -> integer;
      case bit -> boolean_;
      case binary -> hexBinary;
      default -> string;
    };
  }

  private static void register(final XsdType xsdType, final int... javaSqlTypes) {
    for (final int javaSqlType : javaSqlTypes) {
      TYPE_MAP.put(javaSqlType, xsdType);
    }
  }

  /**
   * Gets the IRI of the datatype.
   *
   * @return IRI in the XSD namespace
   */
  public String iri() {
    return NAMESPACE + localName();
  }

  /**
   * Gets the name of the datatype in the XSD namespace.
   *
   * @return Local name, such as {@code dateTime} or {@code boolean}
   */
  public String localName() {
    return switch (this) {
      case double_ -> "double";
      case boolean_ -> "boolean";
      default -> name();
    };
  }
}
