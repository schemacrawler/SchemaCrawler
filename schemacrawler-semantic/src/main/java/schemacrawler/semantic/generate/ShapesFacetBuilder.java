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
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

/**
 * Builds the {@code shapes} facet: the catalog node of the database, then the SHACL shapes of its
 * schemas, tables and their columns, keys and constraints. It runs the contributors in that order:
 * the catalog, then each schema that has tables, then the tables of that schema.
 */
public final class ShapesFacetBuilder implements ModelBuilder {

  private final DirectMappingIris iris;
  private final ShaclShapeIris shapeIris;
  private final String databaseScope;
  private final Catalog catalog;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param databaseScope Scope of the identifier IRIs
   * @param catalog Catalog or catalog projection, whose schemas that have tables are described
   */
  public ShapesFacetBuilder(
      final String baseIri, final String databaseScope, final Catalog catalog) {
    requireNonNull(baseIri, "No base IRI provided");
    iris = new DirectMappingIris(baseIri);
    shapeIris = new ShaclShapeIris(baseIri);
    this.databaseScope = requireNonNull(databaseScope, "No database scope provided");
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
    final ShapeContext context =
        new ShapeContext(catalog, model, iris, shapeIris, new IdentifierIris(databaseScope));
    new CatalogContributor(context).contribute();
    for (final Schema schema : CatalogSchemas.schemasWithTables(catalog)) {
      new SchemaContributor(context, schema).contribute();
      for (final Table table : catalog.getTables(schema)) {
        new TableContributor(context, table).contribute();
      }
    }
    return model;
  }
}
