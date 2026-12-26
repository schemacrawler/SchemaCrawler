/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.foreignKey;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.hasSameGraphAs;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.outputOf;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;

import java.sql.JDBCType;
import org.apache.jena.rdf.model.Model;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;

/** Edge cases of how names become IRIs, each compared with a reviewed Turtle file. */
@EnabledOnJava21
public class IriNamingTest {

  private Model model;
  private ShapeContext context;

  // Known limit, shared with the Direct Mapping: a column named "ref-X" has the
  // same predicate as a
  // foreign key on column X, so both have the same path and the same shape IRI.
  // The one merged shape
  // has the statements of both, and data with that predicate cannot conform.
  @Test
  public void columnNamedLikeALinkPredicateSharesItsPath() throws Exception {
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightTable authors = table("PUBLIC", "AUTHORS");
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    column(books, "ref-AUTHOR_ID", JDBCType.VARCHAR, true);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    new TableContributor(context, books).contribute();

    final String expectedResource = "expected/column-named-like-a-link-predicate.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
  }

  // The two IRI families encode names differently. Identifiers are ASCII, so
  // "\u00e9" is
  // percent-encoded, while Direct Mapping IRIs keep it. Both encode spaces and
  // slashes.
  @Test
  public void namesThatNeedEncoding() throws Exception {
    final LightTable details = table("SALES", "Order Details");
    column(details, "Prix/Unit\u00e9", JDBCType.DECIMAL, false);
    new TableContributor(context, details).contribute();

    final String expectedResource = "expected/names-that-need-encoding.ttl";
    assertThat(outputOf(model), hasSameGraphAs(classpathResource(expectedResource)));
  }

  @BeforeEach
  public void setUp() {
    model = FacetModels.newModel();
    context =
        new ShapeContext(
            mock(Catalog.class),
            model,
            new DirectMappingIris(BASE),
            new ShaclShapeIris(BASE),
            new IdentifierIris());
  }
}
