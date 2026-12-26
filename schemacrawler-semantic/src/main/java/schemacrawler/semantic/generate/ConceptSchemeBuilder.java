/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static schemacrawler.schema.ConceptualObjectType.catalog;
import static schemacrawler.schema.ConceptualObjectType.check_constraint;
import static schemacrawler.schema.ConceptualObjectType.column;
import static schemacrawler.schema.ConceptualObjectType.foreign_key;
import static schemacrawler.schema.ConceptualObjectType.index;
import static schemacrawler.schema.ConceptualObjectType.key_column;
import static schemacrawler.schema.ConceptualObjectType.primary_key;
import static schemacrawler.schema.ConceptualObjectType.schema;
import static schemacrawler.schema.ConceptualObjectType.table;
import static schemacrawler.schema.ConceptualObjectType.table_constraint;
import static schemacrawler.schema.ConceptualObjectType.trigger;
import static schemacrawler.schema.ConceptualObjectType.unique_key;
import static schemacrawler.schema.ConceptualObjectType.view;

import java.util.EnumSet;
import java.util.Set;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import schemacrawler.schema.ConceptualObjectType;

/**
 * Builds the {@code concepts} facet: the SKOS concept scheme of the SchemaCrawler object types. The
 * scheme has the published object types, and all of it comes from {@link ConceptualObjectType}: the
 * labels, the definitions, the hierarchy, the top concepts and the related concepts. Each concept
 * is written with its labels before its definition. It is the same for every catalog.
 */
public final class ConceptSchemeBuilder implements ModelBuilder {

  /**
   * The object types that the output declares as concepts: the ones that a node of the output can
   * carry. An object type that is not in this set is not written, even if the enum defines it.
   */
  private static final Set<ConceptualObjectType> PUBLISHED =
      EnumSet.of(
          catalog,
          schema,
          table,
          view,
          column,
          key_column,
          index,
          table_constraint,
          primary_key,
          unique_key,
          check_constraint,
          foreign_key,
          trigger);

  private static final String LANGUAGE = "en";

  /**
   * The object types that the concept scheme declares, in the order of the enum.
   *
   * @return Published object types
   */
  public static Set<ConceptualObjectType> publishedTypes() {
    return EnumSet.copyOf(PUBLISHED);
  }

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
    final Resource scheme = model.createResource(FacetIris.CONCEPT_NAMESPACE);
    scheme.addProperty(RDF.type, SKOS.ConceptScheme);
    for (final ConceptualObjectType type : PUBLISHED) {
      if (type.broader().isEmpty()) {
        scheme.addProperty(SKOS.hasTopConcept, model.createResource(FacetIris.iri(type)));
      }
    }
    for (final ConceptualObjectType type : PUBLISHED) {
      final Resource concept = model.createResource(FacetIris.iri(type));
      concept.addProperty(RDF.type, SKOS.Concept);
      concept.addProperty(SKOS.inScheme, scheme);
      concept.addProperty(SKOS.prefLabel, type.preferredLabel(), LANGUAGE);
      for (final String alternateLabel : type.alternateLabels()) {
        concept.addProperty(SKOS.altLabel, alternateLabel, LANGUAGE);
      }
      concept.addProperty(SKOS.definition, type.definition(), LANGUAGE);
      if (type.broader().isEmpty()) {
        concept.addProperty(SKOS.topConceptOf, scheme);
      } else {
        concept.addProperty(
            SKOS.broader, model.createResource(FacetIris.iri(type.broader().get())));
      }
      for (final ConceptualObjectType related : type.related()) {
        concept.addProperty(SKOS.related, model.createResource(FacetIris.iri(related)));
      }
    }
    return model;
  }
}
