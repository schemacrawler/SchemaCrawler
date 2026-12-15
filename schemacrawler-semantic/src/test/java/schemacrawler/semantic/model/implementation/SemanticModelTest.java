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
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.io.InputStream;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.shacl.vocabulary.SHACLM;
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
            .withFacets(Set.of(SemanticFacet.shapes))
            .build();

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> model.getGraph(SemanticFacet.header));
    assertThat(e.getMessage(), containsString("header"));
  }

  @Test
  public void allFacetsAreBuiltByDefault(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    assertThat(model.getFacets(), is(EnumSet.allOf(SemanticFacet.class)));
    assertThat(model.getBaseIri(), is(BASE));
  }

  @Test
  public void aMissingCatalogIsRejected() {
    final NullPointerException e =
        assertThrows(NullPointerException.class, () -> SemanticModelBuilder.builder(null));
    assertThat(e.getMessage(), containsString("No catalog provided"));
  }

  @Test
  public void anEmptyCatalogGivesOnlyTheHeaderAndTheConceptScheme() {
    final SemanticModel model = SemanticModelBuilder.builder(lightCatalog()).build();

    assertThat(model.getGraph(SemanticFacet.shapes).isEmpty(), is(true));
    assertThat(
        model.getGraph(SemanticFacet.header).contains(null, RDF.type, OWL2.Ontology), is(true));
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
  public void noFacetsAreRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> SemanticModelBuilder.builder(lightCatalog()).withFacets(Set.of()));
  }

  @Test
  public void onlyRequestedFacetsAreBuilt(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model =
        SemanticModelBuilder.builder(crawl(connectionSource))
            .withFacets(Set.of(SemanticFacet.shapes))
            .build();

    assertThat(model.getFacets(), is(EnumSet.of(SemanticFacet.shapes)));
    final Model graph = model.getGraph();
    assertThat(graph.contains(null, RDF.type, SHACLM.NodeShape), is(true));
    assertThat(graph.contains(null, RDF.type, SKOS.ConceptScheme), is(false));
    assertThat(graph.contains(null, RDF.type, OWL2.Ontology), is(false));
  }

  @Test
  public void subjectsAreDisjointAcrossFacets(final DatabaseConnectionSource connectionSource) {
    final SemanticModel model = SemanticModelBuilder.builder(crawl(connectionSource)).build();

    final Set<Resource> header = subjects(model.getGraph(SemanticFacet.header));
    final Set<Resource> types = subjects(model.getGraph(SemanticFacet.object_types));
    final Set<Resource> shapes = subjects(model.getGraph(SemanticFacet.shapes));
    assertThat(header.isEmpty() || types.isEmpty() || shapes.isEmpty(), is(false));
    assertThat(header.stream().noneMatch(types::contains), is(true));
    assertThat(header.stream().noneMatch(shapes::contains), is(true));
    assertThat(types.stream().noneMatch(shapes::contains), is(true));
    // The header facet holds only the ontology header node, which lists the schemas
    // by IRI
    assertThat(header.size(), is(1));
    assertThat(header.iterator().next().getURI(), is(BASE));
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
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
            LimitOptionsBuilder.builder()
                .includeSchemas(new RegularExpressionInclusionRule(".*\\.BOOKS"))
                .toOptions());
    final Catalog catalog = getCatalog(connectionSource.get(), options);
    final Model union =
        SemanticModelBuilder.builder(catalog).withTitle("Test database").build().getGraph();

    final Model expected = ModelFactory.createDefaultModel();
    try (final InputStream in =
        SemanticModelTest.class.getResourceAsStream("/expected/books-database.ttl")) {
      RDFDataMgr.read(expected, in, Lang.TURTLE);
    }
    assertThat(union.isIsomorphicWith(expected), is(true));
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
  public void theUnionIsInTheOrderOfTheFacetsWhateverOrderWasRequested(
      final DatabaseConnectionSource connectionSource) {
    final SemanticModel model =
        SemanticModelBuilder.builder(crawl(connectionSource))
            .withFacets(List.of(SemanticFacet.shapes, SemanticFacet.header))
            .build();

    final Model union = model.getGraph();
    // The graph lists triples in the order they were added, so the first one is the
    // header's
    final Resource header = union.wrapAsResource(union.getGraph().find().next().getSubject());
    assertThat(header.getURI(), is(BASE));
    assertThat(union.contains(header, RDF.type, OWL2.Ontology), is(true));
    assertThat(model.getGraph().contains(null, RDF.type, SKOS.ConceptScheme), is(false));
  }
}
