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
import us.fatehi.utility.Builder;

/** Builds the {@code header} facet: the ontology header node of the database. */
public final class HeaderFacetBuilder implements Builder<Model> {

  private final DirectMappingIris iris;
  private final String title;
  private final Catalog catalog;
  private final Collection<Schema> schemas;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param title Output title, used as the label of the header; may be blank
   * @param catalog Catalog
   * @param schemas Schemas that have tables in the catalog
   */
  public HeaderFacetBuilder(
      final String baseIri,
      final String title,
      final Catalog catalog,
      final Collection<Schema> schemas) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.title = trimToEmpty(title);
    this.catalog = requireNonNull(catalog, "No catalog provided");
    this.schemas = requireNonNull(schemas, "No schemas provided");
  }

  /**
   * Builds the facet graph.
   *
   * @return Graph with the header node
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    new HeaderBuilder(model, iris, new IdentifierAdapter()).build(catalog, schemas, title);
    return model;
  }
}
