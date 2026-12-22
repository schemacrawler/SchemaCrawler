/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;
import static schemacrawler.utility.MetaDataUtility.isPartial;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ForeignKeyAnnotation;

/**
 * Writes one link property shape for each distinct list of referencing columns of the imported
 * foreign keys of a table. The path is the Direct Mapping reference property IRI, which depends on
 * the columns and not on the name of the foreign key, so foreign keys over the same columns share
 * one shape. The node is the SchemaCrawler identifier of the first of those foreign keys that has
 * one, and is anonymous when none does.
 */
final class ForeignKeyContributor implements TableDetailsContributor {

  private static final Logger LOGGER = Logger.getLogger(ForeignKeyContributor.class.getName());
  private final NodeWriter nodeWriter;
  private final Model model;
  private final DirectMappingIris iris;

  private final IdentifierAdapter identifiers;

  private final KeyColumnContributor keyColumns;

  ForeignKeyContributor(final ShapeContext context, final KeyColumnContributor keyColumns) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    model = context.model();
    iris = context.iris();
    identifiers = context.identifiers();
    this.keyColumns = requireNonNull(keyColumns, "No key column contributor provided");
  }

  /**
   * Adds the link property shapes of a table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  @Override
  public void contribute(final Table table, final Resource tableNode) {
    requireNonNull(table, "No table provided");
    requireNonNull(tableNode, "No table node provided");
    final Map<String, List<ForeignKey>> byPredicate = new LinkedHashMap<>();
    for (final ForeignKey foreignKey : table.getImportedForeignKeys()) {
      byPredicate
          .computeIfAbsent(iris.foreignKey(foreignKey).str(), key -> new ArrayList<>())
          .add(foreignKey);
    }
    for (final Map.Entry<String, List<ForeignKey>> entry : byPredicate.entrySet()) {
      final Resource node = linkNode(entry.getValue());
      tableNode.addProperty(SHACLM.property, node);
      node.addProperty(RDF.type, SHACLM.PropertyShape);
      node.addProperty(SHACLM.path, model.createResource(entry.getKey()));
      addLink(table, node, entry.getValue());
    }
  }

  private void addForeignKey(final Table table, final Resource node, final ForeignKey foreignKey) {
    nodeWriter.addAnnotations(node, foreignKey);
    if (identifiers.of(foreignKey).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A foreign key on table <%s> has no name; its link property has no name or identifier"
              .formatted(table.getFullName()));
    } else {
      nodeWriter.addNameAndLabel(node, foreignKey.getName());
    }
    nodeWriter.addExtracted(node, foreignKey, ForeignKeyAnnotation.values());
    keyColumns.foreignKeyColumns(node, foreignKey);
  }

  private void addLink(final Table table, final Resource node, final List<ForeignKey> foreignKeys) {
    node.addLiteral(SHACLM.maxCount, nodeWriter.integer(1));
    node.addProperty(SHACLM.nodeKind, nodeKind(foreignKeys));

    final ForeignKey first = foreignKeys.get(0);
    if (foreignKeys.size() > 1) {
      LOGGER.log(
          Level.WARNING,
          "Table <%s> has foreign keys that share the same columns, so they share one link property"
              .formatted(table.getFullName()));
    }
    if (isRequired(first)) {
      node.addLiteral(SHACLM.minCount, nodeWriter.integer(1));
    }
    final Set<String> referencedTables =
        foreignKeys.stream()
            .map(foreignKey -> iris.table(foreignKey.getPrimaryKeyTable()).str())
            .collect(Collectors.toSet());
    if (referencedTables.size() == 1) {
      node.addProperty(SHACLM.class_, model.createResource(referencedTables.iterator().next()));
    }
    nodeWriter.addCodeIdentifier(node, first.getName());

    for (final ForeignKey foreignKey : foreignKeys) {
      addForeignKey(table, node, foreignKey);
    }
  }

  /** A link is required only when no referencing column is nullable. */
  private boolean isRequired(final ForeignKey foreignKey) {
    return foreignKey.getColumnReferences().stream()
        .noneMatch(reference -> reference.getForeignKeyColumn().isNullable());
  }

  private Resource linkNode(final List<ForeignKey> foreignKeys) {
    return foreignKeys.stream()
        .map(identifiers::of)
        .flatMap(Optional::stream)
        .findFirst()
        .map(nodeWriter::resource)
        .orElseGet(model::createResource);
  }

  /**
   * The value of a link is the row of a referenced table, which the Direct Mapping identifies by an
   * IRI when the table has a primary key, and by a blank node when it has none. The primary key of
   * a referenced table that is not fully loaded, such as one that a limit rule excluded, is
   * unknown, so any kind of node is allowed.
   */
  private Resource nodeKind(final List<ForeignKey> foreignKeys) {
    final boolean unknownPrimaryKey =
        foreignKeys.stream().anyMatch(foreignKey -> isPartial(foreignKey.getPrimaryKeyTable()));
    if (unknownPrimaryKey) {
      return SHACLM.BlankNodeOrIRI;
    }
    final Set<Boolean> hasPrimaryKey =
        foreignKeys.stream()
            .map(foreignKey -> foreignKey.getPrimaryKeyTable().getPrimaryKey() != null)
            .collect(Collectors.toSet());
    if (hasPrimaryKey.size() > 1) {
      return SHACLM.BlankNodeOrIRI;
    }
    return hasPrimaryKey.contains(Boolean.TRUE) ? SHACLM.IRI : SHACLM.BlankNode;
  }
}
