/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model.implementation;

import static java.util.Objects.requireNonNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import schemacrawler.semantic.generate.FacetModels;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.semantic.model.SemanticModel;

/**
 * Holds one private graph for each facet. Nothing outside the class sees those graphs; every
 * request copies them, since a Jena model is mutable.
 */
final class ImmutableSemanticModel implements SemanticModel {

  private final String baseIri;
  private final List<SemanticFacet> facets;
  private final Map<SemanticFacet, Model> graphs;

  /**
   * Creates a model.
   *
   * @param baseIri Base IRI
   * @param graphs Graph of each facet, in the order the facets were requested
   */
  ImmutableSemanticModel(final String baseIri, final Map<SemanticFacet, Model> graphs) {
    this.baseIri = requireNonNull(baseIri, "No base IRI provided");
    requireNonNull(graphs, "No graphs provided");
    facets = SemanticFacet.distinct(graphs.keySet());
    this.graphs = new EnumMap<>(SemanticFacet.class);
    this.graphs.putAll(graphs);
  }

  /** {@inheritDoc} */
  @Override
  public String getBaseIri() {
    return baseIri;
  }

  /** {@inheritDoc} */
  @Override
  public List<SemanticFacet> getFacets() {
    return facets;
  }

  /** {@inheritDoc} */
  @Override
  public Model getGraph() {
    final Model union = FacetModels.newModel();
    // The union is in the order of the enum, whatever order the facets were
    // requested in
    for (final SemanticFacet facet : SemanticFacet.values()) {
      final Model graph = graphs.get(facet);
      if (graph != null) {
        FacetModels.addTo(union, graph);
      }
    }
    return union;
  }

  /** {@inheritDoc} */
  @Override
  public Model getGraph(final SemanticFacet facet) {
    requireNonNull(facet, "No facet provided");
    final Model graph = graphs.get(facet);
    if (graph == null) {
      throw new IllegalArgumentException(
          "The model was not built with the facet <%s>; it has %s"
              .formatted(
                  facet.cliName(), getFacets().stream().map(SemanticFacet::cliName).toList()));
    }
    final Model copy = FacetModels.newModel();
    FacetModels.addTo(copy, graph);
    return copy;
  }
}
