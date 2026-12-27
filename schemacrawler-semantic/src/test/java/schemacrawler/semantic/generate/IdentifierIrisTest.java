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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.JDBCType;
import java.util.Optional;
import org.apache.jena.irix.IRIx;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.utility.identity.ObjectIds;

@EnabledOnJava21
public class IdentifierIrisTest {

  private static Column column(final Table table, final String name) {
    final Schema schema = table.getSchema();
    final Column column = mock(Column.class);
    when(column.getName()).thenReturn(name);
    when(column.getSchema()).thenReturn(schema);
    when(column.getParent()).thenReturn(table);
    return column;
  }

  private static Table table(final Schema schema, final String name) {
    final Table table = mock(Table.class);
    when(table.getName()).thenReturn(name);
    when(table.getSchema()).thenReturn(schema);
    when(table.getTableType()).thenReturn(new TableType("table"));
    return table;
  }

  private final IdentifierIris adapter = new IdentifierIris();

  @Test
  public void columnIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(
        adapter.ofDatabaseObject(column(table, "TITLE")).get().str(),
        is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/TITLE"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"plain", "a/b", "a b", "café", "注文", "ab", "1A", "A%B"})
  public void columnNamesMatchCoreUris(final String name) {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertIri(column(table, name));
  }

  @Test
  public void keyColumnIri() {
    final LightTable table = MockMetadata.table("PUBLIC", "BOOKS");
    final LightColumn isbn = MockMetadata.column(table, "ISBN", JDBCType.VARCHAR, false);
    final LightPrimaryKey primaryKey = MockMetadata.primaryKey(table, "PK_BOOKS", isbn);
    assertThat(
        adapter.ofKeyColumn(primaryKey, "ISBN").get().str(),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/BOOKS/PK_BOOKS/ISBN"));
  }

  @Test
  public void namelessKeyColumnHasNoIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    final Index index = mock(Index.class);
    when(index.getName()).thenReturn("IDX_TITLE");
    when(index.getParent()).thenReturn(table);
    assertThat(
        adapter.ofKeyColumn(index, "TITLE").get().str(),
        is("urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/BOOKS/IDX_TITLE/TITLE"));
    assertThat(adapter.ofKeyColumn(index, null).isPresent(), is(false));
    assertThat(adapter.ofKeyColumn(index, " ").isPresent(), is(false));
  }

  @Test
  public void namelessKeyHasNoIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    final Index index = mock(Index.class);
    when(index.getName()).thenReturn("");
    when(index.getParent()).thenReturn(table);
    assertThat(adapter.ofDatabaseObject(index).isPresent(), is(false));
  }

  @Test
  public void nothingForNamelessObjects() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(adapter.ofDatabaseObject(column(table, " ")).isPresent(), is(false));
  }

  @Test
  public void schema() {
    assertThat(
        adapter.ofSchema(new SchemaReference(null, "PUBLIC")).get().str(),
        is("urn:dbcatalog:v0:*:schema:*/PUBLIC"));
  }

  @Test
  public void schemaWithoutName() {
    assertThat(
        adapter.ofSchema(new SchemaReference()).get().str(), is("urn:dbcatalog:v0:*:schema:*/*"));
    assertThat(
        adapter.ofSchema(new SchemaReference("shop", null)).get().str(),
        is("urn:dbcatalog:v0:*:schema:shop/*"));
  }

  @Test
  public void tableWithAndWithoutSchema() {
    assertIri(table(new SchemaReference(null, "PUBLIC"), "BOOKS"));
    assertIri(table(null, "BOOKS"));
    assertThat(
        adapter.ofDatabaseObject(table(new SchemaReference(null, "PUBLIC"), "BOOKS")).get().str(),
        is("urn:dbcatalog:v0:*:table:*/PUBLIC/BOOKS"));
  }

  private void assertIri(final DatabaseObject object) {
    final String expected = ObjectIds.of(object).get().toUri().toString();
    final Optional<IRIx> iri = adapter.ofDatabaseObject(object);
    assertThat(iri.isPresent(), is(true));
    assertThat(iri.get().str(), is(expected));
  }
}
