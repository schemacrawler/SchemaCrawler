/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import schemacrawler.schema.EventManipulationType;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.Trigger;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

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
    if (constraint.hasDefinition()) {
      addString(node, sc(ShaclAnnotations.CHECK_DEFINITION), constraint.getDefinition());
    }
    tableNode.addProperty(sc(ShaclAnnotations.CHECK_CONSTRAINT), node);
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
    if (trigger.getEventManipulationTypes() != null) {
      for (final EventManipulationType event : trigger.getEventManipulationTypes()) {
        node.addProperty(sc(ShaclAnnotations.TRIGGER_EVENT), event.toString());
      }
    }
    if (trigger.getConditionTiming() != null
        && trigger.getConditionTiming().toString() != null
        && !"unknown".equalsIgnoreCase(trigger.getConditionTiming().toString())) {
      node.addProperty(
          sc(ShaclAnnotations.TRIGGER_TIMING), trigger.getConditionTiming().toString());
    }
    tableNode.addProperty(sc(ShaclAnnotations.TRIGGER), node);
  }
}
