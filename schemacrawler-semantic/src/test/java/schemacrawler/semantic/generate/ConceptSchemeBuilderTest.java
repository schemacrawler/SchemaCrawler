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

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.EnabledOnJava21;

@EnabledOnJava21
public class ConceptSchemeBuilderTest {

  @Test
  public void buildsTheConceptSchemeInFreshModels() {
    final Model first = new ConceptSchemeBuilder().build();
    final Model second = new ConceptSchemeBuilder().build();

    assertThat(first == second, is(false));
    assertThat(first.listResourcesWithProperty(RDF.type, SKOS.Concept).toList(), hasSize(13));
    assertThat(
        first.contains(
            first.createResource(FacetIris.CONCEPT_NAMESPACE), RDF.type, SKOS.ConceptScheme),
        is(true));
    assertThat(first.getNsPrefixURI(FacetIris.CONCEPT_PREFIX), is(FacetIris.CONCEPT_NAMESPACE));

    final Resource marker = first.createResource("urn:test:marker");
    final Resource markerType = first.createResource("urn:test:type");
    first.add(marker, RDF.type, markerType);
    assertThat(second.contains(marker, RDF.type, markerType), is(false));
  }

  @Test
  public void labelsComeBeforeDefinitions() {
    final Model model = new ConceptSchemeBuilder().build();

    for (final ConceptualObjectType type : ConceptSchemeBuilder.publishedTypes()) {
      // Only a request for all triples is answered in insertion order
      final List<String> predicates =
          model.getGraph().find().toList().stream()
              .filter(triple -> triple.getSubject().getURI().equals(FacetIris.iri(type)))
              .map(triple -> triple.getPredicate().getURI())
              .toList();
      final int definition = predicates.indexOf(SKOS.definition.getURI());
      assertThat(type.name(), definition > 0, is(true));
      assertThat(
          type.name(), predicates.lastIndexOf(SKOS.prefLabel.getURI()) < definition, is(true));
      assertThat(
          type.name(), predicates.lastIndexOf(SKOS.altLabel.getURI()) < definition, is(true));
      final String definitionText =
          model.getResource(FacetIris.iri(type)).getProperty(SKOS.definition).getString();
      assertThat(type.name(), definitionText, is(type.definition()));
    }
  }

  @Test
  public void labelsComeFromTheEnum() {
    final Model model = new ConceptSchemeBuilder().build();

    for (final ConceptualObjectType type : ConceptSchemeBuilder.publishedTypes()) {
      final Resource concept = model.getResource(FacetIris.iri(type));
      final List<Statement> preferred = concept.listProperties(SKOS.prefLabel).toList();
      assertThat(type.name(), preferred, hasSize(1));
      assertThat(type.name(), preferred.get(0).getString(), is(type.preferredLabel()));
      assertThat(type.name(), preferred.get(0).getLanguage(), is("en"));
      final List<Statement> alternate = concept.listProperties(SKOS.altLabel).toList();
      assertThat(
          type.name(),
          alternate.stream().map(Statement::getString).collect(Collectors.toSet()),
          is(Set.copyOf(type.alternateLabels())));
      assertThat(type.name(), alternate, hasSize(type.alternateLabels().size()));
      for (final Statement statement : alternate) {
        assertThat(type.name(), statement.getLanguage(), is("en"));
      }
    }
  }

  @Test
  public void publishedTypesAreTheThirteenOfTheSpecification() {
    assertThat(
        ConceptSchemeBuilder.publishedTypes(),
        is(
            EnumSet.of(
                ConceptualObjectType.catalog,
                ConceptualObjectType.schema,
                ConceptualObjectType.table,
                ConceptualObjectType.view,
                ConceptualObjectType.column,
                ConceptualObjectType.key_column,
                ConceptualObjectType.index,
                ConceptualObjectType.table_constraint,
                ConceptualObjectType.primary_key,
                ConceptualObjectType.unique_key,
                ConceptualObjectType.check_constraint,
                ConceptualObjectType.foreign_key,
                ConceptualObjectType.trigger)));
  }

  @Test
  public void typesThatAreNotPublishedAreNotWritten() {
    final Model model = new ConceptSchemeBuilder().build();

    for (final ConceptualObjectType type :
        List.of(
            ConceptualObjectType.routine,
            ConceptualObjectType.procedure,
            ConceptualObjectType.function,
            ConceptualObjectType.sequence,
            ConceptualObjectType.synonym)) {
      assertThat(type.name(), ConceptSchemeBuilder.publishedTypes().contains(type), is(false));
      assertThat(
          type.name(),
          model.containsResource(model.createResource(FacetIris.iri(type))),
          is(false));
    }
  }
}
