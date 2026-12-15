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

import java.util.Collection;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;

/** Builds the {@code header} facet: the ontology header node of the database. */
public final class HeaderFacetBuilder {

  private final DirectMappingIris iris;
  private final String title;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param title Output title, used as the label of the header; may be blank
   */
  public HeaderFacetBuilder(final String baseIri, final String title) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.title = trimToEmpty(title);
  }

  /**
   * Builds the facet graph.
   *
   * @param catalog Catalog
   * @param schemas Schemas that have tables in the catalog
   * @return Graph with the header node
   */
  public Model build(final Catalog catalog, final Collection<Schema> schemas) {
    final Model model = FacetModels.newModel();
    new HeaderBuilder(model, iris, new IdentifierAdapter()).build(catalog, schemas, title);
    return model;
  }
}
