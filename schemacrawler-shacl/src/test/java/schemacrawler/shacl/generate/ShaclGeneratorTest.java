/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.io.IOException;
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
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;

import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@EnabledOnJava21
@WithTestDatabase
public class ShaclGeneratorTest {

  private static final String BASE = "https://example.org/db/";
  private static final String EXPECTED = "expected/";

  private static Catalog crawl(
      final DatabaseConnectionSource connectionSource, final SchemaCrawlerOptions options) {
    final Connection connection = connectionSource.get();
    return getCatalog(connection, options);
  }

  private static String ntriples(final Model model) {
    final StringWriter writer = new StringWriter();
    RDFDataMgr.write(writer, model, RDFFormat.NTRIPLES_UTF8);
    final String[] lines = writer.toString().split("\n");
    Arrays.sort(lines);
    return String.join("\n", lines);
  }

  @Test
  public void emptyCatalogGivesOnlyAHeader() {
    final Model model = new ShaclGenerator(BASE, "Empty").generate(lightCatalog());

    assertThat(model.contains(model.getResource(BASE), RDF.type, DCAT.Catalog), is(true));
    assertThat(model.listSubjectsWithProperty(RDF.type, DCAT.Dataset).hasNext(), is(false));
    assertThat(model.listSubjectsWithProperty(RDF.type, SHACLM.NodeShape).hasNext(), is(false));
  }

  @Test
  public void everyTableIsAClassAndAShapeAndHasNoTarget(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = new ShaclGenerator(BASE, "").generate(catalog);

    assertThat(model.contains(null, RDF.type, SHACLM.NodeShape), is(true));
    assertThat(model.contains(null, SHACLM.targetClass), is(false));
    assertThat(model.contains(model.getResource(BASE), RDF.type, DCAT.Catalog), is(true));
  }

  @Test
  @CaptureLogs
  public void generatingTwiceGivesTheSameGraph(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model first = new ShaclGenerator(BASE, "T").generate(catalog);
    final Model second = new ShaclGenerator(BASE, "T").generate(catalog);

    assertThat(first.isIsomorphicWith(second), is(true));
    assertThat(ntriples(first), not(""));
    assertThat(logs.contains(Level.SEVERE, ""), is(false));
  }

  @Test
  public void nodesAreWrittenInTheOrderTheyWereCreated(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model model = new ShaclGenerator(BASE, "T").generate(catalog);

    final List<Node> subjects = new ArrayList<>();
    final Iterator<Triple> triples = model.getGraph().find();
    while (triples.hasNext()) {
      final Node subject = triples.next().getSubject();
      if (!subjects.contains(subject)) {
        subjects.add(subject);
      }
    }
    final Node header = NodeFactory.createURI(BASE);
    final Node books = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/");
    final Node authors = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/AUTHORS");
    final Node authorId = NodeFactory.createURI(BASE + "PUBLIC/BOOKS/AUTHORS#ID");
    assertThat(subjects.get(0), is(header));
    assertThat(subjects.indexOf(books) > subjects.indexOf(header), is(true));
    assertThat(subjects.indexOf(authors) > subjects.indexOf(books), is(true));
    assertThat(subjects.indexOf(authorId) > subjects.indexOf(authors), is(true));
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
    final Model model = new ShaclGenerator(BASE, "").generate(catalog);

    final long shapes = model.listSubjectsWithProperty(RDF.type, SHACLM.NodeShape).toList().size();
    assertThat(shapes, is(1L));
    final Resource authors = model.getResource(BASE + "PUBLIC/BOOKS/AUTHORS");
    assertThat(authors.hasProperty(RDF.type, SHACLM.NodeShape), is(true));
    assertThat(model.listSubjectsWithProperty(RDF.type, DCAT.Dataset).toList().size(), is(1));
    assertThat(
        model.contains(model.getResource(BASE + "PUBLIC/BOOKS/"), RDF.type, DCAT.Dataset),
        is(true));
  }

  @Test
  @CaptureLogs
  public void testDatabaseMatchesTheReviewedShapes(
      final DatabaseConnectionSource connectionSource, final CapturedLogs logs) throws IOException {
	    final SchemaCrawlerOptions options =
	            schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
	                LimitOptionsBuilder.builder()
	                    .includeTables(new RegularExpressionInclusionRule(".*\\.BOOKS\\..*"))
	                    .toOptions());
    final Catalog catalog = crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Model actual = new ShaclGenerator(BASE, "Test database").generate(catalog);

    final String expectedResource = EXPECTED + "test-database.ttl";
	final Path actualFile = Path.of("target", "unit_tests_results_output",expectedResource);
    Files.createDirectories(actualFile.getParent());
    RDFDataMgr.write(Files.newOutputStream(actualFile), actual, RDFFormat.TURTLE_BLOCKS);

    try (InputStream in = ShaclGeneratorTest.class.getResourceAsStream(EXPECTED)) {
      assertThat(
          "Expected file is missing: " + expectedResource + "; see " + actualFile, in != null, is(true));
      final Model expected = ModelFactory.createDefaultModel();
      RDFDataMgr.read(expected, in, Lang.TURTLE);
      assertThat("See " + actualFile, actual.isIsomorphicWith(expected), is(true));
    }
  }
}
