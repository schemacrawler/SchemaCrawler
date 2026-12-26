/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model.implementation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.hasSameGraphAs;
import static schemacrawler.semantic.test.utility.extensions.RdfHasContent.outputOf;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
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
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.semantic.model.SemanticModel;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@EnabledOnJava21
@WithTestDatabase
public class SemanticModelTest {

  private static final String BASE = "https://example.org/db/";

  private static Catalog crawl(final DatabaseConnectionSource connectionSource) {
    return getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  private static String sortedNtriples(final Model model) {
    final StringWriter writer = new StringWriter();
    RDFDataMgr.write(writer, model, RDFFormat.NTRIPLES_UTF8);
    final String[] lines = writer.toString().split("\n");
    Arrays.sort(lines);
    return String.join("\n", lines);
  }

  private static Set<Resource> subjects(final Model model) {
    return new HashSet<>(model.listSubjects().toList());
  }

  private static List<Resource> subjectsInOrder(final Model model) {
    final List<Resource> subjects = new ArrayList<>();
    final Iterator<Triple> triples = model.getGraph().find();
    while (triples.hasNext()) {
      final Resource subject = model.wrapAsResource(triples.next().getSubject());
      if (!subjects.contains(subject)) {
        subjects.add(subject);
      }
    }
    return subjects;
  }

  private static List<Triple> triplesOf(final Model model, final Resource subject) {
    final List<Triple> triples = new ArrayList<>();
    for (final Statement statement : model.listStatements(subject, null, (RDFNode) null).toList()) {
      triples.add(statement.asTriple());
    }
    return triples;
  }

  @Test
  public void aFacetThatWasNotBuiltIsRejectedByName() {
    final SemanticModel model =
        SemanticModelBuilder.builder(lightCatalog())
            .withFacets(List.of(SemanticFacet.shapes))
            .build();

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> model.getGraph(SemanticFacet.concepts));
    assertThat(e.getMessage(), containsString("concepts"));
  }

  @Test
  public void allFacetsAreBuiltByDefault(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    assertThat(model.getFacets(), is(List.of(SemanticFacet.values())));
    assertThat(model.getBaseIri(), is(BASE));
  }

  @Test
  public void aMissingCatalogIsRejected() {
    final NullPointerException e =
        assertThrows(NullPointerException.class, () -> SemanticModelBuilder.builder(null));
    assertThat(e.getMessage(), containsString("No catalog provided"));
  }

  @Test
  public void anEmptyCatalogGivesOnlyTheCatalogNodeAndTheConceptScheme() {
    final SemanticModel model = SemanticModelBuilder.builder(lightCatalog()).build();

    final Model shapes = model.getGraph(SemanticFacet.shapes);
    assertThat(shapes.contains(shapes.getResource(BASE), RDF.type, OWL2.Ontology), is(true));
    assertThat(shapes.contains(shapes.getResource(BASE), RDF.type, DCAT.Catalog), is(true));
    assertThat(shapes.contains(null, RDF.type, SHACLM.NodeShape), is(false));
    assertThat(shapes.contains(null, RDF.type, DCAT.Dataset), is(false));
    assertThat(subjects(shapes).size(), is(1));

    final Model concepts = model.getGraph(SemanticFacet.concepts);
    assertThat(concepts.contains(null, RDF.type, SKOS.ConceptScheme), is(true));
    assertThat(concepts.contains(null, RDF.type, OWL2.Ontology), is(false));
  }

  @Test
  public void aTableHasTheSameShapesInAProjectionAndInTheFullCatalog(
      final DatabaseConnectionSource connectionSource) {
    final Catalog catalog = crawl(connectionSource);
    final SchemaCrawlerOptions onlyAuthors =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
            LimitOptionsBuilder.builder()
                .includeTables(new RegularExpressionInclusionRule(".*\\.AUTHORS"))
                .toOptions());
    final Catalog projection =
        CatalogProjectionBuilder.builder(catalog).withOptions(onlyAuthors).build();

    final Model full = SemanticModelBuilder.builder(catalog).build().getGraph(SemanticFacet.shapes);
    final Model narrow =
        SemanticModelBuilder.builder(projection).build().getGraph(SemanticFacet.shapes);

    final String table = BASE + "PUBLIC/BOOKS/AUTHORS";
    int checked = 0;
    for (final Resource subject : narrow.listSubjects().toList()) {
      final String uri = subject.getURI();
      if (uri == null || !uri.startsWith(table)) {
        continue;
      }
      checked++;
      final Model fullTriples = ModelFactory.createDefaultModel();
      triplesOf(full, full.getResource(uri)).forEach(t -> fullTriples.getGraph().add(t));
      final Model narrowTriples = ModelFactory.createDefaultModel();
      triplesOf(narrow, subject).forEach(t -> narrowTriples.getGraph().add(t));
      assertThat(uri, narrowTriples.isIsomorphicWith(fullTriples), is(true));
    }
    assertThat(checked > 1, is(true));
    assertThat(narrow.contains(narrow.getResource(table), RDF.type, SHACLM.NodeShape), is(true));
  }

  @Test
  public void aLocalDatabaseScopeIsAWarningAndTheModelIsStillBuilt() {
    final List<LogRecord> warnings = new ArrayList<>();
    final Handler handler =
        new Handler() {
          @Override
          public void publish(final LogRecord record) {
            if (record.getLevel() == Level.WARNING) {
              warnings.add(record);
            }
          }

          @Override
          public void flush() {}

          @Override
          public void close() {}
        };
    final Logger logger = Logger.getLogger(SemanticModelBuilder.class.getName());
    final Level level = logger.getLevel();
    logger.setLevel(Level.WARNING);
    logger.addHandler(handler);
    try {
      SemanticModelBuilder.builder(lightCatalog()).withDatabaseScope("example.com/books").build();
      SemanticModelBuilder.builder(lightCatalog())
          .withFacets(List.of(SemanticFacet.concepts))
          .build();
      assertThat(warnings.size(), is(0));

      // The default scope, and then the same scope given explicitly
      final SemanticModel model = SemanticModelBuilder.builder(lightCatalog()).build();
      SemanticModelBuilder.builder(lightCatalog()).withDatabaseScope("*").build();
      assertThat(warnings.size(), is(2));
      assertThat(warnings.get(0).getMessage(), containsString("--database-scope"));
      assertThat(model.getGraph().isEmpty(), is(false));
    } finally {
      logger.removeHandler(handler);
      logger.setLevel(level);
    }
  }

  @Test
  public void noFacetsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> SemanticModelBuilder.builder(lightCatalog()).withFacets(List.of()));
  }

  @Test
  public void onlyRequestedFacetsAreBuilt(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model =
        SemanticModelBuilder.builder(crawl(connectionSource))
            .withFacets(List.of(SemanticFacet.shapes))
            .build();

    assertThat(model.getFacets(), is(List.of(SemanticFacet.shapes)));
    final Model graph = model.getGraph();
    assertThat(graph.contains(null, RDF.type, SHACLM.NodeShape), is(true));
    assertThat(graph.contains(null, RDF.type, SKOS.ConceptScheme), is(false));
    assertThat(graph.contains(null, RDF.type, OWL2.Ontology), is(true));
  }

  @Test
  public void subjectsAreDisjointAcrossFacets(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    final Model conceptsGraph = model.getGraph(SemanticFacet.concepts);
    final Model shapesGraph = model.getGraph(SemanticFacet.shapes);
    final Set<Resource> concepts = subjects(conceptsGraph);
    final Set<Resource> shapes = subjects(shapesGraph);
    assertThat(concepts.isEmpty() || shapes.isEmpty(), is(false));
    assertThat(concepts.stream().noneMatch(shapes::contains), is(true));
    final Resource catalog = shapesGraph.getResource(BASE);
    assertThat(shapes.contains(catalog), is(true));
    assertThat(concepts.contains(conceptsGraph.getResource(BASE)), is(false));
  }

  @Test
  public void theCallerOwnsEveryGraph(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    final Model first = model.getGraph(SemanticFacet.shapes);
    final long size = first.size();
    first.add(
        first.createResource("https://example.org/added"), RDF.type, first.createResource("urn:x"));
    first.removeAll(null, SHACLM.name, null);

    assertThat(model.getGraph(SemanticFacet.shapes).size(), is(size));
    assertThat(model.getGraph().contains(null, SHACLM.name), is(true));
    assertThat(
        model.getGraph().contains(first.createResource("https://example.org/added"), RDF.type),
        is(false));
  }

  @Test
  public void theDefaultUnionEqualsTheReviewedTurtle(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final SchemaCrawlerOptions options =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel
            .withLimitOptions(
                LimitOptionsBuilder.builder()
                    .includeSchemas(new RegularExpressionInclusionRule(".*\\.BOOKS"))
                    .toOptions())
            .withTitle("Test database");
    final Catalog catalog = getCatalog(connectionSource.get(), options);
    final Model union = SemanticModelBuilder.builder(catalog).build().getGraph();

    final String expectedResource = "expected/books-database.ttl";
    assertThat(outputOf(union), hasSameGraphAs(classpathResource(expectedResource)));
  }

  @Test
  public void theUnionEqualsTheFacetsCombined(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    final Model combined = ModelFactory.createDefaultModel();
    for (final SemanticFacet facet : SemanticFacet.values()) {
      combined.add(model.getGraph(facet));
    }
    assertThat(sortedNtriples(model.getGraph()), is(sortedNtriples(combined)));
    assertThat(model.getGraph().isIsomorphicWith(combined), is(true));
  }

  @Test
  public void theUnionListsConceptsThenCatalogAndSchemasWhateverOrderWasRequested(
      final DatabaseConnectionSource connectionSource) {
    final SemanticModel model =
        SemanticModelBuilder.builder(crawl(connectionSource))
            .withFacets(List.of(SemanticFacet.shapes, SemanticFacet.concepts))
            .build();

    final Model union = model.getGraph();
    final List<Resource> subjects = subjectsInOrder(union);
    final Resource conceptScheme =
        union.listResourcesWithProperty(RDF.type, SKOS.ConceptScheme).next();
    final Resource catalog = union.getResource(BASE);
    final Resource schema = union.getResource(BASE + "PUBLIC/BOOKS/");
    assertThat(subjects.indexOf(conceptScheme) < subjects.indexOf(catalog), is(true));
    assertThat(subjects.indexOf(catalog) < subjects.indexOf(schema), is(true));
  }
}
