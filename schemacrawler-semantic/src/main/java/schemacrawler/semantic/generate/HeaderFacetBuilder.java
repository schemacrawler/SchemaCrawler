/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import us.fatehi.utility.Builder;

/** Builds the {@code header} facet: the ontology header node of the database. */
public final class HeaderFacetBuilder implements Builder<Model> {

  private final DirectMappingIris iris;
  private final String title;
  private final Catalog catalog;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param title Output title, used as the label of the header; may be blank
   * @param catalog Catalog, whose schemas that have tables are listed
   */
  public HeaderFacetBuilder(final String baseIri, final String title, final Catalog catalog) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.title = trimToEmpty(title);
    this.catalog = requireNonNull(catalog, "No catalog provided");
  }

  /**
   * Builds the facet graph.
   *
   * @return Graph with the header node
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    final ShapeContext context = new ShapeContext(model, iris, new IdentifierAdapter());
    new HeaderBuilder(context, catalog, title).build();
    return model;
  }
}
