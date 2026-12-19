/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.apache.jena.vocabulary.XSD;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.SemanticAnnotation;

/** Creates the models that hold the facets, with the standard prefixes and in creation order. */
public final class FacetModels {

  /** Each prefix of the output with its namespace, so that every prefix sits next to its IRI. */
  private static final Map<String, String> PREFIXES =
      Map.ofEntries(
          Map.entry("sh", SHACLM.NS),
          Map.entry("xsd", XSD.NS),
          Map.entry("rdfs", RDFS.getURI()),
          Map.entry("dcterms", DCTerms.NS),
          Map.entry("dcat", DCAT.NS),
          Map.entry("owl", OWL2.NS),
          Map.entry("skos", SKOS.getURI()),
          Map.entry(SemanticAnnotation.PREFIX, SemanticAnnotation.NAMESPACE),
          Map.entry(ConceptualObjectType.PREFIX, ConceptualObjectType.NAMESPACE));

  /**
   * Adds the triples and the prefixes of one model to another, in the order of the triples of the
   * source.
   *
   * @param target Model to add to
   * @param source Model to read from
   */
  public static void addTo(final Model target, final Model source) {
    requireNonNull(target, "No target model provided");
    requireNonNull(source, "No source model provided");
    target.setNsPrefixes(source.getNsPrefixMap());
    target.add(source);
  }

  /**
   * Creates an empty model that lists its triples in the order they were added, with the standard
   * prefixes.
   *
   * @return New model
   */
  public static Model newModel() {
    final Model model = ModelFactory.createModelForGraph(new InsertionOrderedGraph());
    model.setNsPrefixes(PREFIXES);
    return model;
  }

  private FacetModels() {
    // Prevent instantiation
  }
}
