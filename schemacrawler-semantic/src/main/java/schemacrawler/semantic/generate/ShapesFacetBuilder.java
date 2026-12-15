/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.Collection;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import us.fatehi.utility.Builder;

/**
 * Builds the {@code shapes} facet: the schema containers and the SHACL shapes of each table, with
 * its columns, links, keys, CHECK constraints and triggers. It uses only the tables it is given, so
 * it works on a projection and on an offline snapshot. The shapes of a table do not depend on the
 * other tables.
 */
public final class ShapesFacetBuilder implements Builder<Model> {

  private final DirectMappingIris iris;
  private final Map<Schema, Collection<Table>> tablesBySchema;

  /**
   * Creates a builder.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param tablesBySchema Tables of each schema that has tables, in the order to write them
   */
  public ShapesFacetBuilder(
      final String baseIri, final Map<Schema, Collection<Table>> tablesBySchema) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    this.tablesBySchema = requireNonNull(tablesBySchema, "No tables provided");
  }

  /**
   * Builds the facet graph.
   *
   * @return Graph with the shapes
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    final IdentifierAdapter identifiers = new IdentifierAdapter();

    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    final UniquenessBuilder uniquenessBuilder =
        new UniquenessBuilder(model, iris, identifiers, keyColumns);
    final TableBuilder tableBuilder =
        new TableBuilder(
            model,
            iris,
            identifiers,
            new ColumnBuilder(model, iris, identifiers),
            new ForeignKeyBuilder(model, iris, identifiers, keyColumns),
            uniquenessBuilder,
            new ConstraintBuilder(model, iris, identifiers));
    final SchemaBuilder schemaBuilder = new SchemaBuilder(model, iris, identifiers);

    for (final Map.Entry<Schema, Collection<Table>> entry : tablesBySchema.entrySet()) {
      schemaBuilder.build(entry.getKey(), entry.getValue());
      for (final Table table : entry.getValue()) {
        tableBuilder.build(table);
      }
    }
    return model;
  }
}
