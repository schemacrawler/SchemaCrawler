/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.semantic.generate.MockMetadata.schema;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightTable;

public class CatalogSchemasTest {

  @Test
  public void catalogWithoutSchemas() {
    assertThat(CatalogSchemas.schemasWithTables(lightCatalog()), is(empty()));
  }

  @Test
  public void leavesOutSchemasWithoutTables() {
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightTable orders = table("SALES", "ORDERS");
    final LightProcedure report = new LightProcedure(schema(null, "EMPTY"), "REPORT");
    final Catalog catalog =
        lightCatalog(List.of(books, orders), List.of(report), List.of(), List.of());

    final List<Schema> schemas = CatalogSchemas.schemasWithTables(catalog);

    assertThat(schemas.stream().map(Schema::getFullName).toList(), contains("PUBLIC", "SALES"));
  }

  @Test
  public void rejectsMissingCatalog() {
    assertThrows(NullPointerException.class, () -> CatalogSchemas.schemasWithTables(null));
  }
}
