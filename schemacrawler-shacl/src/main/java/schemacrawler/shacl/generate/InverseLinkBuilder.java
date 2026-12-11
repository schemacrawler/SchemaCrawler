/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Table;

/**
 * Writes the referencing side of each link: a property shape on the shape of the referenced table
 * whose path is the inverse of the link, so that every node that refers to a row of the table with
 * the link is a row of the referencing table. The property shape is a blank node, because its path
 * is a blank path expression, and an IRI invented for it would sit among the Direct Mapping IRIs.
 */
public class InverseLinkBuilder extends AbstractShapeBuilder {

  private final UniquenessBuilder uniqueness;

  public InverseLinkBuilder(
      final Model model,
      final DirectMappingIris iris,
      final IdentifierAdapter identifiers,
      final UniquenessBuilder uniqueness) {
    super(model, iris, identifiers);
    this.uniqueness = requireNonNull(uniqueness, "No uniqueness builder provided");
  }

  /**
   * Adds the inverse shapes of the links of all tables, to the shapes of the referenced tables. A
   * referenced table that is not among the tables gets none, since it has no shape.
   *
   * @param tables Tables that have shapes
   */
  public void build(final Collection<Table> tables) {
    requireNonNull(tables, "No tables provided");
    final Set<String> shaped =
        tables.stream().map(table -> iris.table(table).str()).collect(Collectors.toSet());
    for (final Table table : tables) {
      final Map<String, List<ForeignKey>> byLink = new LinkedHashMap<>();
      for (final ForeignKey foreignKey : table.getImportedForeignKeys()) {
        byLink
            .computeIfAbsent(iris.foreignKey(foreignKey).str(), key -> new ArrayList<>())
            .add(foreignKey);
      }
      for (final Map.Entry<String, List<ForeignKey>> entry : byLink.entrySet()) {
        final Map<String, ForeignKey> byReferencedTable = new LinkedHashMap<>();
        for (final ForeignKey foreignKey : entry.getValue()) {
          byReferencedTable.putIfAbsent(
              iris.table(foreignKey.getPrimaryKeyTable()).str(), foreignKey);
        }
        for (final Map.Entry<String, ForeignKey> target : byReferencedTable.entrySet()) {
          if (shaped.contains(target.getKey())) {
            addInverse(table, entry.getKey(), target.getKey(), target.getValue());
          }
        }
      }
    }
  }

  private void addInverse(
      final Table table, final String link, final String referencedTable, final ForeignKey key) {
    final List<Column> columns =
        key.getColumnReferences().stream().map(ColumnReference::getForeignKeyColumn).toList();
    final Resource shape = model.createResource();
    final Resource path = model.createResource();
    model.createResource(referencedTable).addProperty(SHACLM.property, shape);
    shape.addProperty(RDF.type, SHACLM.PropertyShape);
    shape.addProperty(SHACLM.path, path);
    path.addProperty(SHACLM.inversePath, model.createResource(link));
    shape.addProperty(SHACLM.class_, resource(iris.table(table)));
    final boolean unique = uniqueness.isKey(table, columns);
    if (unique) {
      shape.addLiteral(SHACLM.maxCount, integer(1));
    }
    shape.addProperty(
        SHACLM.message,
        "A node that refers to a row of %s by (%s) must be a row of %s%s"
            .formatted(
                key.getPrimaryKeyTable().getFullName(),
                columns.stream().map(Column::getName).collect(Collectors.joining(", ")),
                table.getFullName(),
                unique ? ", and no two rows may refer to the same row" : ""));
  }
}
