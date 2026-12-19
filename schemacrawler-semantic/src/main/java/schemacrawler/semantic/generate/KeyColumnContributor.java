/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.List;
import org.apache.jena.irix.IRIx;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.ForeignKeyAnnotation;
import schemacrawler.semantic.annotations.KeyAnnotation;

/**
 * Writes the ordered key-column nodes of primary keys, unique constraints, unique indexes and
 * foreign keys. A key-column node is identified by the SchemaCrawler identifier of the key column,
 * and is anonymous when its key has no identifier. It is descriptive and is not a property shape.
 * The foreign key and uniqueness contributors call it for the key columns of the keys they write.
 */
final class KeyColumnContributor {

  private final NodeWriter nodeWriter;
  private final Model model;
  private final DirectMappingIris iris;
  private final IdentifierAdapter identifiers;

  KeyColumnContributor(final ShapeContext context) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    model = context.model();
    iris = context.iris();
    identifiers = context.identifiers();
  }

  /**
   * Describes the columns of a foreign key, in key sequence order, each with the referencing and
   * the referenced column.
   *
   * @param linkNode Node to attach the key columns to
   * @param foreignKey Foreign key
   */
  void foreignKeyColumns(final Resource linkNode, final ForeignKey foreignKey) {
    requireNonNull(linkNode, "No link node provided");
    requireNonNull(foreignKey, "No foreign key provided");
    for (final ColumnReference reference : foreignKey.getColumnReferences()) {
      final int position = reference.getKeySequence();
      final Resource node = keyColumnNode(linkNode, foreignKey, position);
      final Column column = reference.getForeignKeyColumn();
      describe(node, column, position);
      node.addProperty(
          nodeWriter.sc(ForeignKeyAnnotation.references),
          nodeWriter.resource(iris.column(reference.getPrimaryKeyColumn())));
    }
  }

  /**
   * Describes the columns of a primary key, unique constraint or unique index, in order.
   *
   * @param keyNode Node to attach the key columns to
   * @param key Primary key, unique constraint or unique index
   * @param columns Columns of the key, in order
   */
  void keyColumns(
      final Resource keyNode, final DatabaseObject key, final List<? extends Column> columns) {
    requireNonNull(keyNode, "No key node provided");
    requireNonNull(key, "No key provided");
    requireNonNull(columns, "No columns provided");
    int position = 0;
    for (final Column column : columns) {
      position++;
      describe(keyColumnNode(keyNode, key, position), column, position);
    }
  }

  private void describe(final Resource node, final Column column, final int position) {
    final IRIx columnIri = iris.column(column);
    nodeWriter.addNameAndLabel(node, column.getName());
    nodeWriter.addObjectType(node, ConceptualObjectType.key_column);
    node.addLiteral(nodeWriter.sc(KeyAnnotation.ordinal), nodeWriter.integer(position));
    node.addProperty(nodeWriter.sc(KeyAnnotation.column), nodeWriter.resource(columnIri));
  }

  private Resource keyColumnNode(
      final Resource keyNode, final DatabaseObject key, final int position) {
    final Resource node =
        identifiers
            .ofKeyColumn(key, position)
            .map(nodeWriter::resource)
            .orElseGet(model::createResource);
    keyNode.addProperty(nodeWriter.sc(KeyAnnotation.keyColumn), node);
    return node;
  }
}
