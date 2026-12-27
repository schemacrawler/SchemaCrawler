/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.rdf.model.Resource;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.Trigger;
import schemacrawler.semantic.annotations.CheckConstraintAnnotation;
import schemacrawler.semantic.annotations.TableAnnotation;
import schemacrawler.semantic.annotations.TriggerAnnotation;

/**
 * Writes CHECK constraints and triggers as named nodes below their table. They only describe the
 * schema and change nothing that the shapes validate.
 */
final class ConstraintContributor implements TableDetailsContributor {

  private static final Logger LOGGER = Logger.getLogger(ConstraintContributor.class.getName());

  private final NodeWriter nodeWriter;
  private final IdentifierIris identifiers;

  ConstraintContributor(final ShapeContext context) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    identifiers = context.identifiers();
  }

  /**
   * Adds the CHECK constraints and triggers of a table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  @Override
  public void contribute(final Table table, final Resource tableNode) {
    requireNonNull(table, "No table provided");
    requireNonNull(tableNode, "No table node provided");
    for (final TableConstraint constraint : table.getTableConstraints()) {
      if (constraint.getType() == TableConstraintType.check) {
        addCheckConstraint(table, tableNode, constraint);
      }
    }
    for (final Trigger trigger : table.getTriggers()) {
      addTrigger(table, tableNode, trigger);
    }
  }

  private void addCheckConstraint(
      final Table table, final Resource tableNode, final TableConstraint constraint) {
    if (identifiers.ofDatabaseObject(constraint).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A CHECK constraint on table <%s> has no stable identifier, so it is not written"
              .formatted(table.getFullName()));
      return;
    }
    final Resource node = nodeWriter.identifiedOrAnonymous(constraint);
    nodeWriter.addNameAndLabel(node, constraint.getName());
    nodeWriter.addAnnotations(node, constraint);
    nodeWriter.addExtracted(node, constraint, CheckConstraintAnnotation.values());
    tableNode.addProperty(nodeWriter.sc(TableAnnotation.checkConstraint), node);
  }

  private void addTrigger(final Table table, final Resource tableNode, final Trigger trigger) {
    if (identifiers.ofDatabaseObject(trigger).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A trigger on table <%s> has no name, so it is not written"
              .formatted(table.getFullName()));
      return;
    }
    final Resource node = nodeWriter.identifiedOrAnonymous(trigger);
    nodeWriter.addNameAndLabel(node, trigger.getName());
    nodeWriter.addAnnotations(node, trigger);
    nodeWriter.addExtracted(node, trigger, TriggerAnnotation.values());
    tableNode.addProperty(nodeWriter.sc(TableAnnotation.trigger), node);
  }
}
