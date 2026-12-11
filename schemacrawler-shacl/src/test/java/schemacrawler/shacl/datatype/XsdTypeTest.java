/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.datatype;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** Runs on every Java version, because the datatype enum must not load Jena. */
public class XsdTypeTest {

  private static final String XSD = "http://www.w3.org/2001/XMLSchema#";

  /** The XSD local names that differ from the Java types, by the names of java.sql.Types. */
  private static final Map<String, String> EXPECTED =
      Map.ofEntries(
          Map.entry("BIGINT", "integer"),
          Map.entry("INTEGER", "integer"),
          Map.entry("SMALLINT", "integer"),
          Map.entry("TINYINT", "integer"),
          Map.entry("DECIMAL", "decimal"),
          Map.entry("NUMERIC", "decimal"),
          Map.entry("FLOAT", "double"),
          Map.entry("REAL", "double"),
          Map.entry("DOUBLE", "double"),
          Map.entry("BIT", "boolean"),
          Map.entry("BOOLEAN", "boolean"),
          Map.entry("DATE", "date"),
          Map.entry("TIME", "time"),
          Map.entry("TIME_WITH_TIMEZONE", "time"),
          Map.entry("TIMESTAMP", "dateTime"),
          Map.entry("TIMESTAMP_WITH_TIMEZONE", "dateTime"),
          Map.entry("BINARY", "hexBinary"),
          Map.entry("VARBINARY", "hexBinary"),
          Map.entry("LONGVARBINARY", "hexBinary"),
          Map.entry("BLOB", "hexBinary"));

  /** Reads every constant of {@link Types} by name. */
  private static Map<String, Integer> javaSqlTypes() throws IllegalAccessException {
    final Map<String, Integer> types = new TreeMap<>();
    for (final Field field : Types.class.getFields()) {
      if (Modifier.isStatic(field.getModifiers()) && field.getType() == int.class) {
        types.put(field.getName(), field.getInt(null));
      }
    }
    return types;
  }

  @Test
  public void characterTypes() throws Exception {
    final List<String> characterTypes =
        List.of("CHAR", "VARCHAR", "LONGVARCHAR", "NCHAR", "NVARCHAR", "LONGNVARCHAR");
    for (final Map.Entry<String, Integer> type : javaSqlTypes().entrySet()) {
      assertThat(
          type.getKey(),
          XsdType.isCharacterType(type.getValue()),
          is(characterTypes.contains(type.getKey())));
    }
  }

  @Test
  public void everyJavaSqlTypeIsMapped() throws Exception {
    final Map<String, Integer> types = javaSqlTypes();
    assertThat(types.size() > 30, is(true));
    final List<String> wrong = new ArrayList<>();
    for (final Map.Entry<String, Integer> type : types.entrySet()) {
      final String expected = XSD + EXPECTED.getOrDefault(type.getKey(), "string");
      if (!expected.equals(XsdType.valueOf(type.getValue()).iri())) {
        wrong.add(type.getKey());
      }
    }
    assertThat(wrong, hasSize(0));
  }

  @Test
  public void fallbackExcludesMappedAndCharacterTypes() {
    assertThat(XsdType.isFallback(Types.VARCHAR), is(false));
    assertThat(XsdType.isFallback(Types.INTEGER), is(false));
    assertThat(XsdType.isFallback(Types.OTHER), is(true));
    assertThat(XsdType.isFallback(Types.CLOB), is(true));
  }

  @Test
  public void localNames() {
    assertThat(XsdType.double_.localName(), is("double"));
    assertThat(XsdType.boolean_.localName(), is("boolean"));
    assertThat(XsdType.dateTime.localName(), is("dateTime"));
    assertThat(XsdType.hexBinary.name(), is("hexBinary"));
    assertThat(XsdType.string.iri(), is(XSD + "string"));
  }

  @Test
  public void unknownTypeFallsBackToString() {
    assertThat(XsdType.valueOf(Integer.MIN_VALUE), is(XsdType.string));
    assertThat(XsdType.isFallback(Integer.MIN_VALUE), is(true));
  }
}
