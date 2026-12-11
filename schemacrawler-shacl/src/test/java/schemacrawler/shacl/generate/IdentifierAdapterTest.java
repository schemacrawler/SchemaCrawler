/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.apache.jena.irix.IRIx;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.utility.identity.ConstraintId;
import schemacrawler.utility.identity.KeyColumnId;
import schemacrawler.utility.identity.ObjectIds;
import schemacrawler.utility.identity.SchemaId;
import schemacrawler.utility.identity.TableId;

@EnabledOnJava21
public class IdentifierAdapterTest {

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

  private final IdentifierAdapter adapter = new IdentifierAdapter();

  @Test
  public void columnIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(
        adapter.of(column(table, "TITLE")).get().str(),
        is("catalog://tables/PUBLIC.BOOKS/columns/TITLE"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"plain", "a/b", "a b", "café", "注文", "ab", "1", "A%B"})
  public void columnNamesMatchCoreUris(final String name) {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertIri(column(table, name));
  }

  @Test
  public void keyColumnIri() {
    final TableId tableId = new TableId(new SchemaId(null, "PUBLIC"), "BOOKS");
    final ConstraintId keyId = new ConstraintId(tableId, "PK_BOOKS");
    final KeyColumnId keyColumnId = ObjectIds.keyColumn(keyId, 2).get();
    assertThat(
        adapter.iri(keyColumnId).str(), is("catalog://tables/PUBLIC.BOOKS/constraints/PK_BOOKS/2"));
    assertThat(adapter.iri(keyColumnId).str(), is(keyColumnId.toUri().toString()));
  }

  @Test
  public void namelessKeyHasNoIri() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    final Index index = mock(Index.class);
    when(index.getName()).thenReturn("");
    when(index.getParent()).thenReturn(table);
    assertThat(adapter.of(index).isPresent(), is(false));
  }

  @Test
  public void nothingForNamelessObjects() {
    final Table table = table(new SchemaReference(null, "PUBLIC"), "BOOKS");
    assertThat(adapter.of(column(table, " ")).isPresent(), is(false));
    assertThat(adapter.of(new SchemaReference()).isPresent(), is(false));
    assertThat(adapter.of((Schema) null).isPresent(), is(false));
    assertThat(adapter.of((Catalog) null).isPresent(), is(false));
    assertThat(adapter.of((DatabaseObject) null).isPresent(), is(false));
    final Catalog catalog = mock(Catalog.class);
    when(catalog.getName()).thenReturn("");
    assertThat(adapter.of(catalog).isPresent(), is(false));
  }

  @Test
  public void schemaAndCatalog() {
    assertThat(
        adapter.of(new SchemaReference(null, "PUBLIC")).get().str(),
        is("catalog://schemas/PUBLIC"));
    final Catalog catalog = mock(Catalog.class);
    when(catalog.getName()).thenReturn("SHOP");
    assertThat(adapter.of(catalog).get().str(), is("catalog://catalogs/SHOP"));
  }

  @Test
  public void tableWithAndWithoutSchema() {
    assertIri(table(new SchemaReference(null, "PUBLIC"), "BOOKS"));
    assertIri(table(null, "BOOKS"));
    assertThat(
        adapter.of(table(new SchemaReference(null, "PUBLIC"), "BOOKS")).get().str(),
        is("catalog://tables/PUBLIC.BOOKS"));
  }

  private void assertIri(final DatabaseObject object) {
    final String expected = ObjectIds.of(object).get().toUri().toString();
    final Optional<IRIx> iri = adapter.of(object);
    assertThat(iri.isPresent(), is(true));
    assertThat(iri.get().str(), is(expected));
  }
}
