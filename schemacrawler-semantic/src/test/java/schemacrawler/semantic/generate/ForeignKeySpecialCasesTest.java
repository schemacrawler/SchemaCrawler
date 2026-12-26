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
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.foreignKey;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.hasSameGraphAs;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.outputOf;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;

import java.sql.JDBCType;
import java.util.logging.Level;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

/**
 * Edge cases of foreign key link shapes, each compared with a reviewed Turtle file. The test tables
 * have no primary keys, so the links have blank nodes as values.
 */
@EnabledOnJava21
public class ForeignKeySpecialCasesTest {

  private Model model;
  private ForeignKeyContributor contributor;
  private Resource tableNode;
  private LightTable books;
  private LightTable authors;

  // A key with no name has no identifier, so its shape and key column nodes are
  // blank nodes, with
  // no
  // name. A crawl generates missing names, so only a catalog built by other code
  // has such a key.
  @Test
  @CaptureLogs
  public void namelessForeignKeyHasAPathShapeWithoutAnIdentifier(final CapturedLogs logs)
      throws Exception {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, null, authors, authorId, id);
    contributor.contribute(books, tableNode);

    final String expectedResource = "expected/foreign-key-without-a-name.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  // The Direct Mapping names a link by its columns only, so (A, B) and (B, A) are
  // two predicates.
  // Keys over the same columns in a different order must stay two shapes, and
  // must not be merged by
  // sorting the column names.
  @Test
  public void sameColumnsInADifferentOrderAreTwoLinks() throws Exception {
    final LightTable lines = table("PUBLIC", "ORDER_LINES");
    final LightTable orders = table("PUBLIC", "ORDERS");
    final LightColumn orderId = column(lines, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(lines, "LINE_NO", JDBCType.INTEGER, false);
    final LightColumn id = column(orders, "ID", JDBCType.INTEGER, false);
    final LightColumn line = column(orders, "LINE", JDBCType.INTEGER, false);
    foreignKey(lines, "FK_A", orders, new Column[][] {{orderId, id}, {lineNo, line}});
    foreignKey(lines, "FK_B", orders, new Column[][] {{lineNo, line}, {orderId, id}});
    contributor.contribute(lines, model.createResource(BASE + "PUBLIC/ORDER_LINES"));

    final String expectedResource = "expected/foreign-keys-same-columns-different-order.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
  }

  // Keys over the same columns have one predicate, so they share one shape, named
  // by the first key.
  // They reference different tables, so the shape cannot require a class.
  @Test
  @CaptureLogs
  public void sameColumnsToDifferentTablesShareOneLinkWithoutAClass(final CapturedLogs logs)
      throws Exception {
    final LightTable editors = table("PUBLIC", "EDITORS");
    final LightColumn personId = column(books, "PERSON_ID", JDBCType.INTEGER, false);
    final LightColumn authorKey = column(authors, "ID", JDBCType.INTEGER, false);
    final LightColumn editorKey = column(editors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_A", authors, personId, authorKey);
    foreignKey(books, "FK_B", editors, personId, editorKey);
    contributor.contribute(books, tableNode);

    final String expectedResource = "expected/foreign-keys-same-columns-different-tables.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  // Keys over the same columns that reference the same table share one shape,
  // which keeps the class
  // of that table, and carries the name and identifier of each key.
  @Test
  public void sameColumnsToTheSameTableKeepTheClass() throws Exception {
    final LightColumn personId = column(books, "PERSON_ID", JDBCType.INTEGER, false);
    final LightColumn authorKey = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_A", authors, personId, authorKey);
    foreignKey(books, "FK_B", authors, personId, authorKey);
    contributor.contribute(books, tableNode);

    final String expectedResource = "expected/foreign-keys-same-columns-same-table.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
  }

  @BeforeEach
  public void setUp() {
    model = FacetModels.newModel();
    final ShapeContext context =
        new ShapeContext(
            mock(Catalog.class),
            model,
            new DirectMappingIris(BASE),
            new ShaclShapeIris(BASE),
            new IdentifierIris());
    contributor = new ForeignKeyContributor(context, new KeyColumnContributor(context));
    books = table("PUBLIC", "BOOKS");
    authors = table("PUBLIC", "AUTHORS");
    tableNode = model.createResource(BASE + "PUBLIC/BOOKS");
  }
}
