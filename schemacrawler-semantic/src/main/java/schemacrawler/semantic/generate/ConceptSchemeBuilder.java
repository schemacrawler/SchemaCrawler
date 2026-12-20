/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import schemacrawler.semantic.annotations.ConceptualObjectType;

/**
 * Builds the {@code concepts} facet: the SKOS concept scheme of the SchemaCrawler object types. The
 * whole scheme comes from {@link ConceptualObjectType}: the labels, the definitions, the hierarchy,
 * the top concepts and the related concepts. Each concept is written with its labels before its
 * definition. It is the same for every catalog.
 */
public final class ConceptSchemeBuilder implements ModelBuilder {

  private static final String LANGUAGE = "en";

  /** Creates a builder for the {@code concepts} facet. */
  public ConceptSchemeBuilder() {}

  /**
   * Builds the concept scheme model.
   *
   * @return Model with the concept scheme
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    final Resource scheme = model.createResource(ConceptualObjectType.NAMESPACE);
    scheme.addProperty(RDF.type, SKOS.ConceptScheme);
    for (final ConceptualObjectType type : ConceptualObjectType.values()) {
      if (type.isTopConcept()) {
        scheme.addProperty(SKOS.hasTopConcept, model.createResource(type.iri()));
      }
    }
    for (final ConceptualObjectType type : ConceptualObjectType.values()) {
      final Resource concept = model.createResource(type.iri());
      concept.addProperty(RDF.type, SKOS.Concept);
      concept.addProperty(SKOS.inScheme, scheme);
      concept.addProperty(SKOS.prefLabel, type.preferredLabel(), LANGUAGE);
      for (final String alternateLabel : type.alternateLabels()) {
        concept.addProperty(SKOS.altLabel, alternateLabel, LANGUAGE);
      }
      concept.addProperty(SKOS.definition, type.definition(), LANGUAGE);
      if (type.isTopConcept()) {
        concept.addProperty(SKOS.topConceptOf, scheme);
      } else {
        concept.addProperty(SKOS.broader, model.createResource(type.broader().get().iri()));
      }
      for (final ConceptualObjectType related : type.related()) {
        concept.addProperty(SKOS.related, model.createResource(related.iri()));
      }
    }
    return model;
  }
}
