/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model.implementation;

import static java.util.Objects.requireNonNull;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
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
  private final Map<SemanticFacet, Model> graphs;

  ImmutableSemanticModel(final String baseIri, final Map<SemanticFacet, Model> graphs) {
    this.baseIri = requireNonNull(baseIri, "No base IRI provided");
    requireNonNull(graphs, "No graphs provided");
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
  public Set<SemanticFacet> getFacets() {
    return Collections.unmodifiableSet(EnumSet.copyOf(graphs.keySet()));
  }

  /** {@inheritDoc} */
  @Override
  public Model getGraph() {
    final Model union = FacetModels.newModel();
    // The enum order is the order of the union
    for (final SemanticFacet facet : getFacets()) {
      FacetModels.addTo(union, graphs.get(facet));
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
