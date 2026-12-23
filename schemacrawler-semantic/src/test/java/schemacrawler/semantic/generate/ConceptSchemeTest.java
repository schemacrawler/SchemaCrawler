/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static schemacrawler.semantic.SemanticTestUtility.graph;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.Triple;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@EnabledOnJava21
@WithTestDatabase
public class ConceptSchemeTest {

  private static final String BASE = "https://example.org/db/";

  private static void assertLabels(
      final Model model,
      final ConceptualObjectType type,
      final String preferred,
      final String... alternates) {
    final Resource concept = concept(model, type);
    assertThat(type.name(), concept.getProperty(SKOS.prefLabel).getString(), is(preferred));
    assertThat(
        type.name(),
        concept.listProperties(SKOS.altLabel).toList().stream()
            .map(Statement::getString)
            .collect(Collectors.toSet()),
        is(Set.of(alternates)));
  }

  private static Resource concept(final Model model, final ConceptualObjectType type) {
    return model.getResource(FacetIRIs.iri(type));
  }

  private static Catalog crawl(final DatabaseConnectionSource connectionSource) {
    return getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  private static Model generate(final Catalog catalog) {
    return graph(BASE, catalog);
  }

  private static Resource scheme(final Model model) {
    return model.getResource(FacetIRIs.CONCEPT_NAMESPACE);
  }

  private static String type(final Model model, final String iri) {
    final List<Statement> types =
        model
            .getResource(iri)
            .listProperties(model.createProperty(FacetIRIs.iri(ObjectAnnotation.objectType)))
            .toList();
    assertThat(iri, types, hasSize(1));
    return types.get(0).getResource().getURI();
  }

  @Test
  public void codeIdentifiersOnlyOnShapes(final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));
    final Property codeIdentifier =
        model.createProperty("http://www.w3.org/ns/shacl#codeIdentifier");

    assertThat(
        model.getResource(BASE + "PUBLIC/BOOKS/BOOKS").getProperty(codeIdentifier).getString(),
        is("BOOKS"));
    assertThat(
        model
            .getResource("urn:dbcatalog:v1:_:column:PUBLIC/BOOKS/BOOKS/TITLE")
            .getProperty(codeIdentifier)
            .getString(),
        is("TITLE"));
    // A name with a space has no code identifier but keeps its name
    final Resource spaced = model.getResource(BASE + "PUBLIC/BOOKS/Celebrity%20Updates");
    assertThat(spaced.hasProperty(codeIdentifier), is(false));
    // Only shapes carry it
    for (final Statement statement :
        model.listStatements(null, codeIdentifier, (RDFNode) null).toList()) {
      final Resource subject = statement.getSubject();
      assertThat(
          subject.toString(),
          subject.hasProperty(RDF.type, model.getResource("http://www.w3.org/ns/shacl#NodeShape"))
              || subject.hasProperty(
                  RDF.type, model.getResource("http://www.w3.org/ns/shacl#PropertyShape")),
          is(true));
      assertThat(
          statement.getObject().asLiteral().getDatatypeURI(),
          is("http://www.w3.org/2001/XMLSchema#string"));
    }
  }

  @Test
  public void conceptsAreInTheSchemeWithLabelAndDefinition() {
    final Model model = generate(lightCatalog());

    assertThat(model.contains(scheme(model), RDF.type, SKOS.ConceptScheme), is(true));
    assertThat(model.listSubjectsWithProperty(RDF.type, SKOS.Concept).toList(), hasSize(13));
    for (final ConceptualObjectType type : ConceptSchemeBuilder.publishedTypes()) {
      final Resource concept = concept(model, type);
      assertThat(type.name(), concept.hasProperty(RDF.type, SKOS.Concept), is(true));
      assertThat(type.name(), concept.hasProperty(SKOS.inScheme, scheme(model)), is(true));
      final List<Statement> labels = concept.listProperties(SKOS.prefLabel).toList();
      assertThat(type.name(), labels, hasSize(1));
      assertThat(labels.get(0).getString(), is(type.preferredLabel()));
      assertThat(labels.get(0).getLanguage(), is("en"));
      final List<Statement> alternates = concept.listProperties(SKOS.altLabel).toList();
      assertThat(
          type.name(),
          alternates.stream().map(Statement::getString).collect(Collectors.toSet()),
          is(Set.copyOf(type.alternateLabels())));
      for (final Statement alternate : alternates) {
        assertThat(alternate.getLanguage(), is("en"));
      }
      final List<Statement> definitions = concept.listProperties(SKOS.definition).toList();
      assertThat(type.name(), definitions, hasSize(1));
      assertThat(definitions.get(0).getString().isBlank(), is(false));
      assertThat(definitions.get(0).getLanguage(), is("en"));
    }
  }

  @Test
  public void databaseObjectsCarryNoLabels(final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    for (final String iri :
        List.of(
            BASE + "PUBLIC/BOOKS/BOOKS", "urn:dbcatalog:v1:_:column:PUBLIC/BOOKS/BOOKS/TITLE")) {
      final Resource node = model.getResource(iri);
      assertThat(iri, node.hasProperty(SKOS.prefLabel), is(false));
      assertThat(iri, node.hasProperty(SKOS.altLabel), is(false));
      assertThat(iri, node.hasProperty(SKOS.definition), is(false));
    }
  }

  @Test
  public void definitionsStateWhereATermIsNotIso() {
    final Model model = generate(lightCatalog());

    for (final ConceptualObjectType type :
        List.of(ConceptualObjectType.index, ConceptualObjectType.key_column)) {
      assertThat(
          type.name(),
          concept(model, type)
              .getProperty(SKOS.definition)
              .getString()
              .contains("not defined by ISO/IEC 9075"),
          is(true));
    }
  }

  @Test
  public void everyKeyColumnIsAKeyColumn(final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    final Property keyColumn = model.createProperty(FacetIRIs.MODEL_NAMESPACE + "keyColumn");
    final List<Statement> keyColumns =
        model.listStatements(null, keyColumn, (RDFNode) null).toList();
    assertThat(keyColumns.isEmpty(), is(false));
    for (final Statement statement : keyColumns) {
      assertThat(
          statement
              .getObject()
              .asResource()
              .getProperty(model.createProperty(FacetIRIs.iri(ObjectAnnotation.objectType)))
              .getResource()
              .getURI(),
          is(FacetIRIs.iri(ConceptualObjectType.key_column)));
    }
  }

  @Test
  public void everyObjectTypeOfANodeIsADeclaredConcept(
      final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    final Property objectType = model.createProperty(FacetIRIs.iri(ObjectAnnotation.objectType));
    final List<Statement> statements =
        model.listStatements(null, objectType, (RDFNode) null).toList();
    assertThat(statements.isEmpty(), is(false));
    for (final Statement statement : statements) {
      final Resource type = statement.getObject().asResource();
      assertThat(type.getURI(), type.hasProperty(RDF.type, SKOS.Concept), is(true));
    }
  }

  @Test
  public void hierarchyAndTopConcepts() {
    final Model model = generate(lightCatalog());

    assertThat(
        concept(model, ConceptualObjectType.view)
            .hasProperty(SKOS.broader, concept(model, ConceptualObjectType.table)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.foreign_key)
            .hasProperty(SKOS.broader, concept(model, ConceptualObjectType.table_constraint)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.key_column)
            .hasProperty(SKOS.broader, concept(model, ConceptualObjectType.column)),
        is(true));
    for (final ConceptualObjectType type :
        List.of(
            ConceptualObjectType.primary_key,
            ConceptualObjectType.unique_key,
            ConceptualObjectType.check_constraint,
            ConceptualObjectType.foreign_key)) {
      assertThat(
          type.name(),
          concept(model, type)
              .hasProperty(SKOS.broader, concept(model, ConceptualObjectType.table_constraint)),
          is(true));
    }
    final List<ConceptualObjectType> narrower =
        List.of(
            ConceptualObjectType.view,
            ConceptualObjectType.key_column,
            ConceptualObjectType.primary_key,
            ConceptualObjectType.unique_key,
            ConceptualObjectType.check_constraint,
            ConceptualObjectType.foreign_key);
    for (final ConceptualObjectType type : ConceptSchemeBuilder.publishedTypes()) {
      final boolean top = !narrower.contains(type);
      assertThat(
          type.name(), concept(model, type).hasProperty(SKOS.topConceptOf, scheme(model)), is(top));
      assertThat(
          type.name(),
          scheme(model).hasProperty(SKOS.hasTopConcept, concept(model, type)),
          is(top));
    }
  }

  @Test
  public void isoLabels() {
    final Model model = generate(lightCatalog());

    assertLabels(model, ConceptualObjectType.primary_key, "primary key constraint");
    assertLabels(model, ConceptualObjectType.unique_key, "unique constraint", "unique key");
    assertLabels(model, ConceptualObjectType.check_constraint, "check constraint");
    assertLabels(
        model,
        ConceptualObjectType.foreign_key,
        "referential constraint",
        "foreign key constraint");
    assertLabels(model, ConceptualObjectType.view, "view", "viewed table");
  }

  @Test
  public void noOldNamespace(final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    final Iterator<Triple> triples = model.getGraph().find();
    while (triples.hasNext()) {
      final Triple triple = triples.next();
      assertThat(
          triple.getPredicate().getURI().startsWith("https://www.schemacrawler.com/ns/shacl#"),
          is(false));
    }
    assertThat(model.getNsPrefixURI("sc"), is("https://www.schemacrawler.com/ns/model#"));
    assertThat(model.getNsPrefixURI("scc"), is("https://www.schemacrawler.com/ns/concept#"));
  }

  @Test
  public void objectTypesOfTheTestDatabase(final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    assertThat(type(model, BASE), is(FacetIRIs.iri(ConceptualObjectType.catalog)));
    assertThat(type(model, BASE + "PUBLIC/BOOKS/"), is(FacetIRIs.iri(ConceptualObjectType.schema)));
    assertThat(
        type(model, BASE + "PUBLIC/BOOKS/BOOKS"), is(FacetIRIs.iri(ConceptualObjectType.table)));
    assertThat(
        type(model, BASE + "PUBLIC/BOOKS/AUTHORSLIST"),
        is(FacetIRIs.iri(ConceptualObjectType.view)));
    assertThat(
        type(model, "urn:dbcatalog:v1:_:column:PUBLIC/BOOKS/BOOKS/TITLE"),
        is(FacetIRIs.iri(ConceptualObjectType.column)));
    assertThat(
        type(model, "urn:dbcatalog:v1:_:primary_key:PUBLIC/BOOKS/AUTHORS/PK_AUTHORS"),
        is(FacetIRIs.iri(ConceptualObjectType.primary_key)));
    // The one object type is not repeated as a broader concept
    final Property objectType = model.createProperty(FacetIRIs.iri(ObjectAnnotation.objectType));
    for (final Statement statement :
        model.listStatements(null, objectType, (RDFNode) null).toList()) {
      assertThat(
          statement.getObject().asResource().getURI(), startsWith(FacetIRIs.CONCEPT_NAMESPACE));
    }
    assertThat(
        model.contains(
            null, model.createProperty("https://www.schemacrawler.com/ns/shacl#simpleTypeName")),
        is(false));
    assertThat(
        model.contains(null, model.createProperty(FacetIRIs.MODEL_NAMESPACE + "simpleTypeName")),
        is(false));
  }

  @Test
  public void relatedConcepts() {
    final Model model = generate(lightCatalog());

    assertThat(
        concept(model, ConceptualObjectType.table)
            .hasProperty(SKOS.related, concept(model, ConceptualObjectType.column)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.schema)
            .hasProperty(SKOS.related, concept(model, ConceptualObjectType.table)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.catalog)
            .hasProperty(SKOS.related, concept(model, ConceptualObjectType.schema)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.table)
            .hasProperty(SKOS.related, concept(model, ConceptualObjectType.index)),
        is(true));
    assertThat(
        concept(model, ConceptualObjectType.table)
            .hasProperty(SKOS.related, concept(model, ConceptualObjectType.trigger)),
        is(true));
    for (final ConceptualObjectType type :
        List.of(
            ConceptualObjectType.primary_key,
            ConceptualObjectType.unique_key,
            ConceptualObjectType.foreign_key)) {
      assertThat(
          type.name(),
          concept(model, ConceptualObjectType.key_column)
              .hasProperty(SKOS.related, concept(model, type)),
          is(true));
    }
  }

  @Test
  public void schemeComesBeforeTheCatalogNodeAndTheSchemas(
      final DatabaseConnectionSource connectionSource) {
    final Model model = generate(crawl(connectionSource));

    final List<Node> subjects = new ArrayList<>();
    final Iterator<Triple> triples = model.getGraph().find();
    while (triples.hasNext()) {
      final Node subject = triples.next().getSubject();
      if (!subjects.contains(subject)) {
        subjects.add(subject);
      }
    }
    final int catalog = subjects.indexOf(model.getResource(BASE).asNode());
    final int firstConcept = subjects.indexOf(scheme(model).asNode());
    final int firstSchema = subjects.indexOf(model.getResource(BASE + "PUBLIC/BOOKS/").asNode());
    assertThat(firstConcept, is(0));
    final int lastConcept =
        subjects.stream()
            .filter(Node::isURI)
            .filter(node -> node.getURI().startsWith(FacetIRIs.CONCEPT_NAMESPACE))
            .mapToInt(subjects::indexOf)
            .max()
            .orElseThrow();
    assertThat(lastConcept < catalog, is(true));
    assertThat(catalog < firstSchema, is(true));
  }
}
