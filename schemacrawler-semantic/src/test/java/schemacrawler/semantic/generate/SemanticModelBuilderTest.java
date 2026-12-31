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
import static schemacrawler.semantic.SemanticTestUtility.graph;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.hasSameGraphAs;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;
import static us.fatehi.test.utility.TestUtility.deleteIfPossible;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.file.Files;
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
    final Node authorId = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/AUTHORS#shape:ID");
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

    // Column and foreign key Direct Mapping IRIs are predicates of the data, so
    // only
    // shape IRIs may be subjects with a fragment
    assertThat(
        model.listSubjects().toList().stream()
            .filter(Resource::isURIResource)
            .map(Resource::getURI)
            .filter(uri -> uri.startsWith(BASE) && uri.contains("#"))
            .filter(uri -> !uri.contains("#shape:") && !uri.contains("#unique:"))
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
                .includeTables(new RegularExpressionInclusionRule(".*BOOKS\\.AUTHORS"))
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
  public void shapesOfTwoBaseIrisCanBeMerged(final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model merged = ModelFactory.createDefaultModel();
    for (final String base : List.of(BASE, "https://test.example.org/db/")) {
      final byte[] shapes =
          new RdfWriter(new SemanticOptions(base, null, "*"))
              .write(catalog, RdfOutputFormat.turtle);
      RDFDataMgr.read(merged, new ByteArrayInputStream(shapes), Lang.TURTLE);
    }

    final List<Resource> propertyShapes =
        merged.listSubjectsWithProperty(RDF.type, SHACLM.PropertyShape).toList();
    assertThat(propertyShapes, is(not(empty())));
    for (final Resource shape : propertyShapes) {
      assertThat(shape.toString(), shape.listProperties(SHACLM.path).toList().size(), is(1));
    }
    final List<Resource> constraints =
        merged.listSubjectsWithProperty(RDF.type, SHACLM.SPARQLConstraint).toList();
    assertThat(constraints, is(not(empty())));
    for (final Resource constraint : constraints) {
      assertThat(
          constraint.toString(), constraint.listProperties(SHACLM.select).toList().size(), is(1));
    }
    assertThat(Shapes.parse(merged).numShapes() > 0, is(true));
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
    final TestOutputStream roundTrip = new TestOutputStream();
    try (roundTrip) {
      RDFDataMgr.write(roundTrip, generatedModel, RDFFormat.TURTLE_BLOCKS);
    }
    try (final InputStream in = Files.newInputStream(roundTrip.getFilePath())) {
      final Model actualModel = ModelFactory.createDefaultModel();
      RDFDataMgr.read(actualModel, in, Lang.TURTLE);
      assertThat(
          "Generated Turtle round-trip", generatedModel.isIsomorphicWith(actualModel), is(true));
    } finally {
      deleteIfPossible(roundTrip.getFilePath());
    }

    // Test 2: Compare the output of the rdf command, which has the SchemaCrawler
    // header, with the
    // reviewed model.
    final TestOutputStream out = new TestOutputStream();
    try (out) {
      out.write(
          new RdfWriter(new SemanticOptions(BASE, null, "*"))
              .write(catalog, RdfOutputFormat.turtle));
    }
    final String expectedResource = "expected/books-database.ttl";
    assertThat(outputOf(out.getFilePath()), hasSameGraphAs(classpathResource(expectedResource)));
  }
}
