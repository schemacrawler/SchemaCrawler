/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;

/**
 * Builds the {@code shapes} facet: the catalog node of the database, then the SHACL shapes of its
 * schemas, tables and their columns, keys and constraints. It starts the {@link
 * CatalogContributor}, which calls the schema contributors, which call the table contributors.
 */
public final class ShapesFacetBuilder implements ModelBuilder {

  private final DirectMappingIris iris;
  private final Catalog catalog;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param catalog Catalog or catalog projection, whose schemas that have tables are described
   */
  public ShapesFacetBuilder(final String baseIri, final Catalog catalog) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.catalog = requireNonNull(catalog, "No catalog provided");
  }

  /**
   * Builds the facet graph.
   *
   * @return Graph with the shapes
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    final ShapeContext context = new ShapeContext(catalog, model, iris, new IdentifierAdapter());
    // The catalog contributes its schemas, and each schema its tables
    new CatalogContributor(context).contribute();
    return model;
  }
}
