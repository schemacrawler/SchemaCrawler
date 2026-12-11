/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.ForeignKeyDeferrability;
import schemacrawler.schema.ForeignKeyUpdateRule;
import schemacrawler.schema.Table;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

/**
 * Writes one link property shape for each distinct list of referencing columns of the imported
 * foreign keys of a table. The node is the Direct Mapping reference property IRI, which depends on
 * the columns and not on the name of the foreign key, so foreign keys over the same columns share
 * one shape.
 */
public class ForeignKeyBuilder extends AbstractShapeBuilder {

  private static final Logger LOGGER = Logger.getLogger(ForeignKeyBuilder.class.getName());

  private final DirectMappingIris iris;
  private final KeyColumnBuilder keyColumns;

  public ForeignKeyBuilder(
      final Model model,
      final DirectMappingIris iris,
      final IdentifierAdapter identifiers,
      final KeyColumnBuilder keyColumns) {
    super(model, identifiers);
    this.iris = iris;
    this.keyColumns = keyColumns;
  }

  /**
   * Adds the link property shapes of a table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  public void build(final Table table, final Resource tableNode) {
    final Map<String, List<ForeignKey>> byPredicate = new LinkedHashMap<>();
    for (final ForeignKey foreignKey : table.getImportedForeignKeys()) {
      byPredicate
          .computeIfAbsent(iris.foreignKey(foreignKey).str(), key -> new ArrayList<>())
          .add(foreignKey);
    }
    for (final Map.Entry<String, List<ForeignKey>> entry : byPredicate.entrySet()) {
      final Resource node = model.createResource(entry.getKey());
      tableNode.addProperty(SHACLM.property, node);
      addLink(table, node, entry.getValue());
    }
  }

  private void addForeignKey(final Table table, final Resource node, final ForeignKey foreignKey) {
    if (identifiers.of(foreignKey).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A foreign key on table <%s> has no name; its link property has no name or identifier"
              .formatted(table.getFullName()));
    } else {
      addNames(node, foreignKey);
      addIdentifier(node, foreignKey);
    }
    final ForeignKeyUpdateRule updateRule = foreignKey.getUpdateRule();
    if (updateRule != null && updateRule != ForeignKeyUpdateRule.unknown) {
      node.addProperty(sc(ShaclAnnotations.UPDATE_RULE), updateRule.toString());
    }
    final ForeignKeyUpdateRule deleteRule = foreignKey.getDeleteRule();
    if (deleteRule != null && deleteRule != ForeignKeyUpdateRule.unknown) {
      node.addProperty(sc(ShaclAnnotations.DELETE_RULE), deleteRule.toString());
    }
    final ForeignKeyDeferrability deferrability = foreignKey.getDeferrability();
    if (deferrability != null && deferrability != ForeignKeyDeferrability.unknown) {
      node.addProperty(sc(ShaclAnnotations.DEFERRABILITY), deferrability.toString());
    }
    keyColumns.foreignKeyColumns(node, foreignKey);
  }

  private void addLink(final Table table, final Resource node, final List<ForeignKey> foreignKeys) {
    node.addProperty(RDF.type, SHACLM.PropertyShape);
    node.addProperty(SHACLM.path, node);
    node.addLiteral(SHACLM.maxCount, integer(1));

    final ForeignKey first = foreignKeys.get(0);
    if (foreignKeys.size() > 1) {
      LOGGER.log(
          Level.WARNING,
          "Table <%s> has foreign keys that share the same columns, so they share one link property"
              .formatted(table.getFullName()));
    }
    if (isRequired(first)) {
      node.addLiteral(SHACLM.minCount, integer(1));
    }
    final Set<String> referencedTables =
        foreignKeys.stream()
            .map(foreignKey -> iris.table(foreignKey.getPrimaryKeyTable()).str())
            .collect(Collectors.toSet());
    if (referencedTables.size() == 1) {
      node.addProperty(SHACLM.class_, model.createResource(referencedTables.iterator().next()));
    }
    node.addProperty(SHACLM.message, message(first, referencedTables.size() == 1));

    for (final ForeignKey foreignKey : foreignKeys) {
      addForeignKey(table, node, foreignKey);
    }
  }

  /** A link is required only when no referencing column is nullable. */
  private boolean isRequired(final ForeignKey foreignKey) {
    return foreignKey.getColumnReferences().stream()
        .noneMatch(reference -> reference.getForeignKeyColumn().isNullable());
  }

  private String message(final ForeignKey foreignKey, final boolean singleTarget) {
    final String columns =
        foreignKey.getColumnReferences().stream()
            .sorted(Comparator.comparingInt(ColumnReference::getKeySequence))
            .map(reference -> reference.getForeignKeyColumn().getName())
            .collect(Collectors.joining(", "));
    if (singleTarget) {
      return "The link (%s) must refer to a row of %s"
          .formatted(columns, foreignKey.getPrimaryKeyTable().getFullName());
    }
    return "The link (%s) must refer to a row of a referenced table".formatted(columns);
  }
}
