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
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

/**
 * Builds the {@code shapes} facet: the catalog node of the database, then the SHACL shapes of its
 * schemas, tables and their columns, keys and constraints.
 */
public final class ShapesFacetBuilder implements ModelBuilder {

  private final DirectMappingIris iris;
  private final String title;
  private final Catalog catalog;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param title Output title, used as the label of the catalog node; may be blank
   * @param catalog Catalog or catalog projection, whose schemas that have tables are described
   */
  public ShapesFacetBuilder(final String baseIri, final String title, final Catalog catalog) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.title = trimToEmpty(title);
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
    final ShapeContext context = new ShapeContext(model, iris, new IdentifierAdapter());
    new CatalogBuilder(context, catalog, title).build();

    final Map<Schema, Collection<Table>> tablesBySchema = CatalogSchemas.tablesBySchema(catalog);
    for (final Map.Entry<Schema, Collection<Table>> entry : tablesBySchema.entrySet()) {
      final Schema schema = entry.getKey();
      final Collection<Table> tables = entry.getValue();
      new SchemaBuilder(context, schema, tables).build();
      for (final Table table : tables) {
        new TableBuilder(context, table).build();
      }
    }
    return model;
  }
}
