/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.Trigger;
import schemacrawler.shacl.annotations.CheckConstraintAnnotation;
import schemacrawler.shacl.annotations.TableAnnotation;
import schemacrawler.shacl.annotations.TriggerAnnotation;

/**
 * Writes CHECK constraints and triggers as named nodes below their table. They only describe the
 * schema and change nothing that the shapes validate.
 */
public class ConstraintBuilder extends AbstractShapeBuilder {

  private static final Logger LOGGER = Logger.getLogger(ConstraintBuilder.class.getName());

  public ConstraintBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    super(model, iris, identifiers);
  }

  /**
   * Adds the CHECK constraints and triggers of a table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  public void build(final Table table, final Resource tableNode) {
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
    if (identifiers.of(constraint).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A CHECK constraint on table <%s> has no name, so it is not written"
              .formatted(table.getFullName()));
      return;
    }
    final Resource node = identifiedOrAnonymous(constraint);
    addNameAndLabel(node, constraint.getName());
    addAnnotations(node, constraint);
    addExtracted(node, constraint, CheckConstraintAnnotation.values());
    tableNode.addProperty(sc(TableAnnotation.checkConstraint), node);
  }

  private void addTrigger(final Table table, final Resource tableNode, final Trigger trigger) {
    if (identifiers.of(trigger).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A trigger on table <%s> has no name, so it is not written"
              .formatted(table.getFullName()));
      return;
    }
    final Resource node = identifiedOrAnonymous(trigger);
    addNameAndLabel(node, trigger.getName());
    addAnnotations(node, trigger);
    addExtracted(node, trigger, TriggerAnnotation.values());
    tableNode.addProperty(sc(TableAnnotation.trigger), node);
  }
}
