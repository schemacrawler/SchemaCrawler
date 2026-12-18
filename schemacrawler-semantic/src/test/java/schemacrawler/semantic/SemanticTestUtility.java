/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic;

import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.semantic.model.implementation.SemanticModelBuilder;

/** Builds the graph of a semantic model with all facets, for tests. */
public final class SemanticTestUtility {

  /**
   * Builds the union of all facets of a catalog.
   *
   * @param baseIri Base IRI
   * @param title Title of the catalog node, may be blank
   * @param catalog Catalog or catalog projection
   * @return Graph of all facets
   */
  public static Model graph(final String baseIri, final String title, final Catalog catalog) {
    return SemanticModelBuilder.builder(catalog)
        .withBaseIri(baseIri)
        .withTitle(title)
        .build()
        .getGraph();
  }

  private SemanticTestUtility() {
    // Prevent instantiation
  }
}
