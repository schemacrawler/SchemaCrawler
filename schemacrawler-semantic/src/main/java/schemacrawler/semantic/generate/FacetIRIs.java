/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import us.fatehi.utility.UtilityMarker;

/**
 * The namespaces and prefixes of the SchemaCrawler vocabularies, and the IRIs of their terms. The
 * vocabulary types hold no IRI, so the generator makes the IRIs.
 */
@UtilityMarker
public final class FacetIRIs {

  /** Namespace of the object type concepts, which is also the IRI of the concept scheme. */
  public static final String CONCEPT_NAMESPACE = "https://www.schemacrawler.com/ns/concept#";

  /** Preferred prefix of the object type concepts. */
  public static final String CONCEPT_PREFIX = "scc";

  /** Namespace of the SchemaCrawler vocabulary of annotations. */
  public static final String MODEL_NAMESPACE = "https://www.schemacrawler.com/ns/model#";

  /** Preferred prefix of the vocabulary of annotations. */
  public static final String MODEL_PREFIX = "sc";

  /**
   * Gets the full IRI of an object type concept.
   *
   * @param type Object type
   * @return IRI, which is the concept namespace followed by the name of the object type
   */
  public static String iri(final ConceptualObjectType type) {
    requireNonNull(type, "No object type provided");
    return CONCEPT_NAMESPACE + type.name();
  }

  /**
   * Gets the full IRI of an annotation.
   *
   * @param term Annotation
   * @return IRI, which is the model namespace followed by the name of the annotation
   */
  public static String iri(final SemanticAnnotation<?> term) {
    requireNonNull(term, "No annotation provided");
    return MODEL_NAMESPACE + term.name();
  }

  private FacetIRIs() {
    // Prevent instantiation
  }
}
