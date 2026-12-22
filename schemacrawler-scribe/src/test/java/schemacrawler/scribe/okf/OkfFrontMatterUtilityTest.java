/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static schemacrawler.utility.TableRowCountsUtility.TABLE_ROW_COUNT_KEY;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.scribe.okf.frontmatter.DatabaseObjectDescription;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.test.utility.crawl.LightTrigger;
import schemacrawler.tools.utility.EntityModelType;
import schemacrawler.tools.utility.TableImportanceUtility;
import schemacrawler.tools.utility.TableTraits;

public class OkfFrontMatterUtilityTest {

  @Test
  public void tableAttributesDeriveExpectedFlags() {
    final LightTable delegate = new LightTable(new SchemaReference("PUBLIC", "BOOKS"), "BOOKS");
    delegate.setPrimaryKey(new LightPrimaryKey(delegate.addColumn("PK_COL")));
    delegate.addTrigger(new LightTrigger(delegate, "TRG_BOOKS"));
    delegate.setAttribute(TABLE_ROW_COUNT_KEY, 0L);

    final Table table =
        (Table)
            Proxy.newProxyInstance(
                Table.class.getClassLoader(),
                new Class<?>[] {Table.class},
                (proxy, method, args) -> {
                  if ("isSelfReferencing".equals(method.getName())) {
                    return true;
                  }
                  try {
                    return method.invoke(delegate, args);
                  } catch (final InvocationTargetException e) {
                    throw e.getCause();
                  }
                });

    final TableTraits attributes = TableImportanceUtility.tableTraitsfrom(table);
    assertThat(attributes.noPrimaryKey(), is(nullValue()));
    assertThat(attributes.selfReferencing(), is(Boolean.TRUE));
    assertThat(attributes.hasTriggers(), is(Boolean.TRUE));
    assertThat(attributes.emptyTable(), is(Boolean.TRUE));
    assertThat(attributes.entityModelType(), is(EntityModelType.strong_entity));
  }

  @Test
  public void tableAttributesDoNotMarkEmptyWhenRowCountUnavailable() {
    final LightTable table = new LightTable(new SchemaReference("PUBLIC", "BOOKS"), "BOOKS");
    final TableTraits attributes = TableImportanceUtility.tableTraitsfrom(table);
    assertThat(attributes.emptyTable(), is(nullValue()));
  }

  @Test
  public void objectDescriptionResourceIsTheCatalogUri() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");

    final DatabaseObjectDescription table =
        FrontMatterUtility.objectDescription(new LightTable(schema, "order details"));
    assertThat(
        table.resource().toString(), is("urn:dbcatalog:v1:_:table:PUBLIC/BOOKS/order%20details"));

    final DatabaseObjectDescription routine =
        FrontMatterUtility.objectDescription(new LightProcedure(schema, "find order"));
    assertThat(
        routine.resource().toString(),
        is("urn:dbcatalog:v1:_:procedure:PUBLIC/BOOKS/find%20order/find%20order_specific"));
  }

  @Test
  public void objectDescriptionResourceEncodesSlash() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    final DatabaseObjectDescription table =
        FrontMatterUtility.objectDescription(new LightTable(schema, "a/b"));
    assertThat(table.resource().toString(), is("urn:dbcatalog:v1:_:table:PUBLIC/BOOKS/a%2Fb"));
  }

  @Test
  public void objectDescriptionResourceIsAsciiForSpaceSlashAndNonAscii() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    final DatabaseObjectDescription table =
        FrontMatterUtility.objectDescription(new LightTable(schema, "caf\u00E9 a/b"));
    final String resource = table.resource().toString();
    assertThat(resource, is("urn:dbcatalog:v1:_:table:PUBLIC/BOOKS/caf%C3%A9%20a%2Fb"));
    assertThat(table.resource().toASCIIString(), is(resource));
  }

  @Test
  public void objectDescriptionWithoutAnIdentifierHasNoResource() {
    final DatabaseObject unknown = mock(DatabaseObject.class);
    when(unknown.getName()).thenReturn("unknown");
    when(unknown.getFullName()).thenReturn("PUBLIC.BOOKS.unknown");
    when(unknown.getSchema()).thenReturn(new SchemaReference("PUBLIC", "BOOKS"));
    assertThat(FrontMatterUtility.objectDescription(unknown).resource(), is(nullValue()));
    assertThat(FrontMatterUtility.objectDescription(null).resource(), is(nullValue()));
  }
}
