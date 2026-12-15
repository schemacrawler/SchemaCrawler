/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model;

import java.util.List;
import org.apache.jena.rdf.model.Model;

/**
 * An immutable semantic model of a catalog, built from the facets that were asked for. Each facet
 * is a separate RDF graph, and the facets are joined only by IRI.
 */
public interface SemanticModel {

  /**
   * Gets the base IRI of the Direct Mapping IRIs in the model.
   *
   * @return Base IRI, which ends with a slash
   */
  String getBaseIri();

  /**
   * Gets the facets this model was built with.
   *
   * @return Immutable list of facets, in the order they were requested, without duplicates
   */
  List<SemanticFacet> getFacets();

  /**
   * Gets the union of the facet graphs, listing the header first, then the object types, then the
   * shapes, whatever order the facets were requested in. Each call returns a new graph that the
   * caller owns.
   *
   * @return New graph with the standard prefixes
   */
  Model getGraph();

  /**
   * Gets the graph of one facet. Each call returns a new graph that the caller owns.
   *
   * @param facet Facet that the model was built with
   * @return New graph with the standard prefixes
   * @throws IllegalArgumentException If the model was not built with the facet
   */
  Model getGraph(SemanticFacet facet);
}
