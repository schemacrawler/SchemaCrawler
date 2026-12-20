/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;
import static schemacrawler.utility.MetaDataUtility.hasSystemGeneratedName;

import java.util.List;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Routine;
import schemacrawler.schema.RoutineParameter;
import schemacrawler.schema.Sequence;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.Trigger;
import us.fatehi.utility.UtilityMarker;

/**
 * Reads the names of the objects in a catalog. This is the only code that reads the catalog. It
 * leaves out objects with a system-generated name, since the database made up that name.
 */
@UtilityMarker
final class CatalogNames {

  static Names read(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");

    final Names.Builder names = Names.builder();
    for (final Table table : catalog.getTables()) {
      readTable(names, table);
    }
    for (final Routine routine : catalog.getRoutines()) {
      readRoutine(names, routine);
    }
    for (final Sequence sequence : catalog.getSequences()) {
      add(names, ObjectKind.SEQUENCE, sequence);
    }
    for (final Synonym synonym : catalog.getSynonyms()) {
      add(names, ObjectKind.SYNONYM, synonym);
    }
    return names.build();
  }

  /** Adds the name of a top-level object, unless the database generated it. */
  private static void add(
      final Names.Builder names, final ObjectKind kind, final DatabaseObject object) {
    if (!hasSystemGeneratedName(object)) {
      names.add(kind, object);
    }
  }

  /**
   * Adds the name of a contained object, unless the database generated it. A generated name, such
   * as {@code 2200_16386_1_not_null}, says nothing about the schema.
   */
  private static void add(
      final Names.Builder names, final ObjectKind kind, final DependantObject<?> object) {
    if (!hasSystemGeneratedName(object)) {
      names.add(kind, object);
    }
  }

  private static void readRoutine(final Names.Builder names, final Routine routine) {
    add(names, ObjectKind.ROUTINE, routine);
    final List<RoutineParameter<? extends Routine>> parameters = routine.getParameters();
    for (final RoutineParameter<? extends Routine> parameter : parameters) {
      add(names, ObjectKind.PARAMETER, parameter);
    }
  }

  private static void readTable(final Names.Builder names, final Table table) {
    add(names, ObjectKind.TABLE, table);
    for (final Column column : table.getColumns()) {
      add(names, ObjectKind.COLUMN, column);
    }
    final PrimaryKey primaryKey = table.getPrimaryKey();
    if (primaryKey != null) {
      add(names, ObjectKind.CONSTRAINT, primaryKey);
    }
    for (final ForeignKey foreignKey : table.getForeignKeys()) {
      add(names, ObjectKind.CONSTRAINT, foreignKey);
    }
    for (final TableConstraint constraint : table.getTableConstraints()) {
      add(names, ObjectKind.CONSTRAINT, constraint);
    }
    for (final Index index : table.getIndexes()) {
      add(names, ObjectKind.INDEX, index);
    }
    for (final Trigger trigger : table.getTriggers()) {
      add(names, ObjectKind.TRIGGER, trigger);
    }
  }

  private CatalogNames() {
    // Utility class
  }
}
