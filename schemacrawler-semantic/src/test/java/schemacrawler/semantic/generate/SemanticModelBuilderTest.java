/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.semantic.SemanticTestUtility.graph;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;
import static us.fatehi.test.utility.TestUtility.deleteIfPossible;
import static us.fatehi.test.utility.TestUtility.moveTestOutputToExpected;

import java.io.InputStream;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.logging.Level;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.shacl.Shapes;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.Test;
import schemacrawler.filter.CatalogProjectionBuilder;
import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.command.RdfOutputFormat;
import schemacrawler.semantic.command.options.SemanticOptions;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.semantic.model.implementation.SemanticModelBuilder;
import schemacrawler.semantic.render.RdfWriter;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.test.utility.TestOutputStream;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.ioresource.ClasspathInputResource;

@EnabledOnJava21
@WithTestDatabase
public class SemanticModelBuilderTest {

  private static final String BASE = "https://example.org/db/";

  private static void assertHiddenReferencedTables(final Model model, final Resource nodeKind) {
    // The command refuses to write a graph that is not valid SHACL
    assertThat(Shapes.parse(model).numShapes() > 0, is(true));
    final String bookAuthors = BASE + "PUBLIC/BOOKS/BOOKAUTHORS";
    final Resource bookAuthorsShape = model.getResource(bookAuthors);
    assertThat(bookAuthorsShape.hasProperty(RDF.type, SHACLM.NodeShape), is(true));
    for (final String column : new String[] {"BOOKID", "AUTHORID"}) {
      final Resource link = linkShape(model, bookAuthors + "#ref-" + column);
      assertThat(bookAuthorsShape.hasProperty(SHACLM.property, link), is(true));
      assertThat(link.hasProperty(RDF.type, SHACLM.PropertyShape), is(true));
      assertThat(link.hasProperty(SHACLM.nodeKind, nodeKind), is(true));
    }
    for (final String hidden : new String[] {"BOOKS", "AUTHORS"}) {
      final Resource hiddenTable = model.getResource(BASE + "PUBLIC/BOOKS/" + hidden);
      assertThat(hiddenTable.hasProperty(SHACLM.name), is(false));
      assertThat(model.contains(hiddenTable, null, (RDFNode) null), is(false));
    }
    final Resource bookLink = linkShape(model, bookAuthors + "#ref-BOOKID");
    assertThat(
        bookLink.getProperty(SHACLM.class_).getResource().getURI(),
        is(BASE + "PUBLIC/BOOKS/BOOKS"));
    final Resource authorLink = linkShape(model, bookAuthors + "#ref-AUTHORID");
    assertThat(
        authorLink.getProperty(SHACLM.class_).getResource().getURI(),
        is(BASE + "PUBLIC/BOOKS/AUTHORS"));
  }

  private static Catalog crawl(
      final DatabaseConnectionSource connectionSource, final SchemaCrawlerOptions options) {
    final Connection connection = connectionSource.get();
    return getCatalog(connection, options);
  }

  private static Resource linkShape(final Model model, final String path) {
    return model.listSubjectsWithProperty(SHACLM.path, model.getResource(path)).next();
  }

  private static String ntriples(final Model model) {
    final StringWriter writer = new StringWriter();
    RDFDataMgr.write(writer, model, RDFFormat.NTRIPLES_UTF8);
    final String[] lines = writer.toString().split("\n");
    Arrays.sort(lines);
    return String.join("\n", lines);
  }

  private static SchemaCrawlerOptions onlyBookAuthors() {
    return schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
        LimitOptionsBuilder.builder()
            .includeTables(new RegularExpressionInclusionRule(".*\\.BOOKAUTHORS"))
            .toOptions());
  }

  @Test
  public void emptyCatalogGivesOnlyTheCatalogNode() {
    final Model model = graph(BASE, lightCatalog());

    assertThat(model.contains(model.getResource(BASE), RDF.type, OWL2.Ontology), is(true));
    assertThat(model.contains(model.getResource(BASE), RDF.type, DCAT.Catalog), is(true));
    assertThat(model.listSubjectsWithProperty(RDF.type, DCAT.Dataset).hasNext(), is(false));
    assertThat(model.listSubjectsWithProperty(RDF.type, SHACLM.NodeShape).hasNext(), is(false));
  }

  @Test
  public void everyTableIsAClassAndAShapeAndHasNoTarget(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = graph(BASE, catalog);

    assertThat(model.contains(null, RDF.type, SHACLM.NodeShape), is(true));
    assertThat(model.contains(null, SHACLM.targetClass), is(false));
    assertThat(model.contains(model.getResource(BASE), RDF.type, DCAT.Catalog), is(true));
  }

  @Test
  @CaptureLogs
  public void generatingTwiceGivesTheSameGraph(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model first = graph(BASE, catalog);
    final Model second = graph(BASE, catalog);

    assertThat(first.isIsomorphicWith(second), is(true));
    assertThat(ntriples(first), not(""));
    assertThat(logs.contains(Level.SEVERE, ""), is(false));
  }

  @Test
  public void linkToATableExcludedByALimitRuleIsKept(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, onlyBookAuthors());
    final Model model = graph(BASE, catalog);

    // The referenced tables are only partly loaded, and so their primary keys are
    // unknown
    assertHiddenReferencedTables(model, SHACLM.BlankNodeOrIRI);
  }

  @Test
  public void linkToATableHiddenByAProjectionIsKept(
      final DatabaseConnectionSource connectionSource) {
    final Catalog baseline =
        crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Catalog projection =
        CatalogProjectionBuilder.builder(baseline).withOptions(onlyBookAuthors()).build();
    final Model model = graph(BASE, projection);

    // The referenced tables are fully loaded, and so their primary keys are known
    assertHiddenReferencedTables(model, SHACLM.IRI);
  }

  @Test
  public void nodesAreWrittenInTheOrderTheyWereCreated(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = graph(BASE, catalog);

    final List<Node> subjects = new ArrayList<>();
    final Iterator<Triple> triples = model.getGraph().find();
    while (triples.hasNext()) {
      final Node subject = triples.next().getSubject();
      if (!subjects.contains(subject)) {
        subjects.add(subject);
      }
    }
    final Node conceptScheme =
        model.listResourcesWithProperty(RDF.type, SKOS.ConceptScheme).next().asNode();
    final Node catalogNode = NodeFactory.createURI(BASE);
    final Node books = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/");
    final Node authors = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/AUTHORS");
    final Node authorId =
        NodeFactory.createURI("urn:dbcatalog:v1:_:column:PUBLIC/BOOKS/AUTHORS/ID");
    assertThat(subjects.get(0), is(conceptScheme));
    assertThat(subjects.indexOf(books) > subjects.indexOf(catalogNode), is(true));
    assertThat(subjects.indexOf(authors) > subjects.indexOf(books), is(true));
    assertThat(subjects.indexOf(authorId) > subjects.indexOf(authors), is(true));
  }

  @Test
  public void predicatesAreNeverSubjectsAndPropertiesAreShapes(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = graph(BASE, catalog);

    // Column and foreign key Direct Mapping IRIs are the only IRIs under the base IRI
    // that have a fragment
    assertThat(
        model.listSubjects().toList().stream()
            .filter(Resource::isURIResource)
            .map(Resource::getURI)
            .filter(uri -> uri.startsWith(BASE) && uri.contains("#"))
            .toList(),
        is(empty()));
    final List<RDFNode> properties = model.listObjectsOfProperty(SHACLM.property).toList();
    assertThat(properties, is(not(empty())));
    for (final RDFNode property : properties) {
      assertThat(
          property.toString(),
          property.asResource().hasProperty(RDF.type, SHACLM.PropertyShape),
          is(true));
    }
  }

  @Test
  public void projectionKeepsOnlySelectedTablesAndTheirSchemas(
      final DatabaseConnectionSource connectionSource) {
    final SchemaCrawlerOptions options =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
            LimitOptionsBuilder.builder()
                .includeTables(new RegularExpressionInclusionRule(".*\\.AUTHORS"))
                .toOptions());
    final Catalog catalog = crawl(connectionSource, options);
    final Model model = graph(BASE, catalog);

    final long shapes = model.listSubjectsWithProperty(RDF.type, SHACLM.NodeShape).toList().size();
    assertThat(shapes, is(1L));
    final Resource authors = model.getResource(BASE + "PUBLIC/BOOKS/AUTHORS");
    assertThat(authors.hasProperty(RDF.type, SHACLM.NodeShape), is(true));
  }

  @Test
  public void shapesFacetStartsWithTheCatalogNode() {
    final Model model =
        SemanticModelBuilder.builder(lightCatalog())
            .withFacets(List.of(SemanticFacet.shapes))
            .build()
            .getGraph();
    final Iterator<Triple> triples = model.getGraph().find();

    assertThat(triples.next().getSubject(), is(NodeFactory.createURI(BASE)));
  }

  @Test
  public void shapesHaveNoMessagesAndNoInversePaths(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = graph(BASE, catalog);

    // The catalog has NOT NULL columns, foreign keys and keys, which used to carry
    // messages and inverse path shapes
    assertThat(model.contains(null, SHACLM.minCount), is(true));
    assertThat(model.contains(null, SHACLM.sparql), is(true));
    assertThat(model.contains(null, SHACLM.class_), is(true));
    assertThat(model.contains(null, SHACLM.message), is(false));
    assertThat(model.contains(null, SHACLM.inversePath), is(false));
  }

  @Test
  @CaptureLogs
  public void testDatabaseMatchesTheReviewedShapes(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) throws Exception {

    final SchemaCrawlerOptions options =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel
            .withLimitOptions(
                LimitOptionsBuilder.builder()
                    .includeSchemas(new RegularExpressionInclusionRule(".*\\.BOOKS"))
                    .toOptions())
            .withTitle("Test database");
    final Catalog catalog = crawl(connectionSource, options);
    final Model generatedModel = graph(BASE, catalog);

    // Test 1: Read back the generated Turtle and verify that the model is
    // unchanged.
    final TestOutputStream out = new TestOutputStream();
    try (out) {
      RDFDataMgr.write(out, generatedModel, RDFFormat.TURTLE_BLOCKS);
    }

    try {
      try (final InputStream in = Files.newInputStream(out.getFilePath())) {
        final Model actualModel = ModelFactory.createDefaultModel();
        RDFDataMgr.read(actualModel, in, Lang.TURTLE);
        assertThat(
            "Generated Turtle round-trip", generatedModel.isIsomorphicWith(actualModel), is(true));
      }

      // Test 2: Compare the reviewed model and regenerate output under target on
      // mismatch.
      final String expectedResultsResource = "expected/books-database.ttl";
      final Model expectedModel = ModelFactory.createDefaultModel();
      boolean matches = false;
      try (final InputStream in =
          new ClasspathInputResource(expectedResultsResource).openNewInputStream()) {
        RDFDataMgr.read(expectedModel, in, Lang.TURTLE);
        matches = generatedModel.isIsomorphicWith(expectedModel);
      } catch (final Exception e) {
        // Ignore
      } finally {
        if (!matches) {
          // Regenerate the file as the rdf command writes it, with the SchemaCrawler
          // header
          final byte[] regenerated =
              new RdfWriter(new SemanticOptions(BASE, null)).write(catalog, RdfOutputFormat.turtle);
          Files.write(out.getFilePath(), regenerated);
          final Path testOutputTargetFilePath =
              moveTestOutputToExpected(out.getFilePath(), expectedResultsResource);
          fail("Expected results in " + testOutputTargetFilePath);
        }
      }
    } finally {
      deleteIfPossible(out.getFilePath());
    }
  }
}
