/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.semantic.EnabledOnJava21;

@EnabledOnJava21
public class DirectMappingIrisTest {

  private static final String BASE = "https://example.org/db/";

  private static Column column(final Table table, final String name) {
    final Column column = mock(Column.class);
    when(column.getName()).thenReturn(name);
    when(column.getParent()).thenReturn(table);
    return column;
  }

  private static void named(final ForeignKey foreignKey, final Table table) {
    when(foreignKey.getName()).thenReturn("FK_NAME");
    when(foreignKey.getParent()).thenReturn(table);
    when(foreignKey.getForeignKeyTable()).thenReturn(table);
  }

  private static ColumnReference reference(final Column column, final int sequence) {
    final ColumnReference reference = mock(ColumnReference.class);
    when(reference.getForeignKeyColumn()).thenReturn(column);
    when(reference.getKeySequence()).thenReturn(sequence);
    return reference;
  }

  private static Table table(final Schema schema, final String name) {
    final Table table = mock(Table.class);
    when(table.getName()).thenReturn(name);
    when(table.getSchema()).thenReturn(schema);
    when(table.getTableType()).thenReturn(new TableType("table"));
    return table;
  }

  private final DirectMappingIris iris = new DirectMappingIris(BASE);

  @Test
  public void baseIriGetsATrailingSlash() {
    final DirectMappingIris withoutSlash = new DirectMappingIris("https://data.example.com/shop");
    assertThat(withoutSlash.catalog().str(), is("https://data.example.com/shop/"));
    assertThat(
        withoutSlash.table(table(new SchemaReference(null, "PUBLIC"), "BOOKS")).str(),
        is("https://data.example.com/shop/PUBLIC/BOOKS"));
  }

  @Test
  public void catalogAndSchema() {
    assertThat(iris.catalog().str(), is(BASE));
    assertThat(iris.schema(new SchemaReference(null, "PUBLIC")).str(), is(BASE + "PUBLIC/"));
    assertThat(iris.schema(new SchemaReference()).str(), is(BASE + "_/"));
  }

  @Test
  public void shapeIris() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    final String books = BASE + "PUBLIC/BOOKS";
    assertThat(iris.columnShape(column(table, "TITLE")).str(), is(books + "#shape:TITLE"));
    assertThat(
        iris.columnShape(column(table, "ref-AUTHOR_ID")).str(),
        is(books + "#shape:ref-AUTHOR_ID"));
    assertThat(
        iris.linkShape(books + "#ref-ORDER_ID;LINE_NO").str(),
        is(books + "#shape:ref-ORDER_ID;LINE_NO"));
    assertThat(
        iris.uniquenessShape(table, List.of(column(table, "ORDER_ID"), column(table, "LINE_NO")))
            .str(),
        is(books + "#unique:ORDER_ID;LINE_NO"));
    assertThat(iris.columnShape(column(table, "a:b;c")).str(), is(books + "#shape:a%3Ab%3Bc"));
    assertThat(
        iris.uniquenessShape(table, List.of(column(table, "a:b;c"))).str(),
        is(books + "#unique:a%3Ab%3Bc"));
  }

  @Test
  public void columnIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(iris.column(column(table, "TITLE")).str(), is(BASE + "PUBLIC/BOOKS#TITLE"));
  }

  @Test
  public void compositeForeignKeyUsesKeySequenceOrder() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "ORDER_LINES");
    final ForeignKey foreignKey = mock(ForeignKey.class);
    final ColumnReference second = reference(column(table, "LINE_NO"), 2);
    final ColumnReference first = reference(column(table, "ORDER_ID"), 1);
    named(foreignKey, table);
    when(foreignKey.getColumnReferences()).thenReturn(List.of(second, first));
    assertThat(
        iris.foreignKey(foreignKey).str(), is(BASE + "PUBLIC/ORDER_LINES#ref-ORDER_ID;LINE_NO"));
  }

  @Test
  public void namesAreEncodedAsR2rmlIriSafeForms() {
    final Table table = table(new SchemaReference(null, "SALES"), "Order Details");
    assertThat(iris.table(table).str(), is(BASE + "SALES/Order%20Details"));
    assertThat(iris.column(column(table, "A/B")).str(), is(BASE + "SALES/Order%20Details#A%2FB"));
    assertThat(iris.column(column(table, "a;b")).str(), is(BASE + "SALES/Order%20Details#a%3Bb"));
    assertThat(iris.column(column(table, "a#b")).str(), is(BASE + "SALES/Order%20Details#a%23b"));
    assertThat(iris.column(column(table, "a=b")).str(), is(BASE + "SALES/Order%20Details#a%3Db"));
    assertThat(
        iris.column(column(table, "a:b@c")).str(), is(BASE + "SALES/Order%20Details#a%3Ab%40c"));
    assertThat(iris.column(column(table, "-._~")).str(), is(BASE + "SALES/Order%20Details#-._~"));
  }

  @Test
  public void nonAsciiLettersAreKept() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "caf\u00e9");
    assertThat(iris.table(table).str(), is(BASE + "PUBLIC/caf\u00e9"));
    assertThat(
        iris.column(column(table, "\u8449\u7be4\u6b63")).str(),
        is(BASE + "PUBLIC/caf\u00e9#\u8449\u7be4\u6b63"));
  }

  @Test
  public void privateUseAndControlCharactersAreEncoded() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(iris.column(column(table, "a\ue000b")).str(), is(BASE + "PUBLIC/BOOKS#a%EE%80%80b"));
    assertThat(iris.column(column(table, "a\tb")).str(), is(BASE + "PUBLIC/BOOKS#a%09b"));
    assertThat(iris.column(column(table, "a\"b")).str(), is(BASE + "PUBLIC/BOOKS#a%22b"));
    assertThat(iris.column(column(table, "a\ud800b")).str(), is(BASE + "PUBLIC/BOOKS#a%EF%BF%BDb"));
  }

  @Test
  public void sameTableNameInTwoSchemas() {
    final String one = iris.table(table(new SchemaReference(null, "PUBLIC"), "BOOKS")).str();
    final String two = iris.table(table(new SchemaReference(null, "ARCHIVE"), "BOOKS")).str();
    assertThat(one, not(two));
  }

  @Test
  public void schemaNamesAreNeverQuoted() {
    // The full name of this schema is the quoted "my schema"
    assertThat(
        iris.table(table(new SchemaReference(null, "my schema"), "BOOKS")).str(),
        is(BASE + "my%20schema/BOOKS"));
    assertThat(
        iris.table(table(new SchemaReference("a.b", "c d"), "BOOKS")).str(),
        is(BASE + "a.b/c%20d/BOOKS"));
    assertThat(iris.schema(new SchemaReference("SHOP", "PUBLIC")).str(), is(BASE + "SHOP/PUBLIC/"));
  }

  @Test
  public void singleColumnForeignKey() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    final ForeignKey foreignKey = mock(ForeignKey.class);
    final ColumnReference only = reference(column(table, "AUTHOR_ID"), 1);
    named(foreignKey, table);
    when(foreignKey.getColumnReferences()).thenReturn(List.of(only));
    assertThat(iris.foreignKey(foreignKey).str(), is(BASE + "PUBLIC/BOOKS#ref-AUTHOR_ID"));
  }

  @Test
  public void tablesWithAndWithoutCatalog() {
    assertThat(
        iris.table(table(new SchemaReference(null, "PUBLIC"), "BOOKS")).str(),
        is(BASE + "PUBLIC/BOOKS"));
    assertThat(
        iris.table(table(new SchemaReference("SHOP", "PUBLIC"), "BOOKS")).str(),
        is(BASE + "SHOP/PUBLIC/BOOKS"));
    assertThat(
        iris.table(table(new SchemaReference("SHOP", null), "BOOKS")).str(),
        is(BASE + "SHOP/BOOKS"));
    assertThat(iris.table(table(new SchemaReference(), "BOOKS")).str(), is(BASE + "_/BOOKS"));
    assertThat(iris.table(table(null, "BOOKS")).str(), is(BASE + "_/BOOKS"));
  }
}
