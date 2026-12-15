/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import java.sql.JDBCType;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import schemacrawler.schema.Column;
import schemacrawler.schema.IndexType;
import schemacrawler.schema.PartialDatabaseObject;
import schemacrawler.schema.Schema;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightForeignKey;
import schemacrawler.test.utility.crawl.LightIndex;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.test.utility.crawl.LightTableConstraint;
import schemacrawler.test.utility.crawl.LightTablePartial;
import schemacrawler.test.utility.crawl.LightTrigger;

/**
 * Builds small metadata objects for the builder tests, from the light objects of the SchemaCrawler
 * API tests. A column that is not part of a key is not significant, until a test says it is.
 */
final class MockMetadata {

  static final String BASE = "https://example.org/db/";

  static LightColumn column(
      final LightTable table, final String name, final JDBCType type, final boolean nullable) {
    final LightColumn column = table.addDataColumn(name, type.getName());
    // A table that is not fully loaded cannot list its columns, and holds only the
    // one that is
    // added
    column.setOrdinalPosition(
        table instanceof PartialDatabaseObject ? 1 : table.getColumns().size());
    column.setNullable(nullable);
    // A light column is part of a primary key and a unique index until it is told
    // it is not
    column.setPartOfPrimaryKey(false);
    column.setPartOfUniqueIndex(false);
    return column;
  }

  static LightForeignKey foreignKey(
      final LightTable table,
      final String name,
      final LightTable referenced,
      final Column from,
      final Column to) {
    return foreignKey(table, name, referenced, new Column[][] {{from, to}});
  }

  static LightForeignKey foreignKey(
      final LightTable table,
      final String name,
      final LightTable referenced,
      final Column[][] pairs) {
    final LightForeignKey foreignKey = new LightForeignKey(name, table, referenced);
    for (final Column[] pair : pairs) {
      foreignKey.addColumnReference(pair[0], pair[1]);
    }
    foreignKey.withTableQualifiedName();
    table.addImportedForeignKey(foreignKey);
    return foreignKey;
  }

  static LightIndex index(
      final LightTable table, final String name, final boolean unique, final Column... columns) {
    final LightIndex index = new LightIndex(table, name);
    for (final Column column : columns) {
      index.addColumn(column);
    }
    index.setIndexType(IndexType.hashed);
    index.setUnique(unique);
    index.withTableQualifiedName();
    table.addIndex(index);
    return index;
  }

  static Model model() {
    return ModelFactory.createDefaultModel();
  }

  /**
   * Creates a table that is not fully loaded, as for a table that a limit rule excluded but that a
   * foreign key references. Asking it for its primary key fails, as it does for a real one.
   */
  static LightTablePartial partialTable(final String schemaName, final String name) {
    return new LightTablePartial(schema(null, schemaName), name);
  }

  static LightPrimaryKey primaryKey(
      final LightTable table, final String name, final LightColumn... columns) {
    final LightPrimaryKey primaryKey = new LightPrimaryKey(name, columns);
    primaryKey.withTableQualifiedName();
    table.setPrimaryKey(primaryKey);
    for (final LightColumn column : columns) {
      column.setPartOfPrimaryKey(true);
    }
    return primaryKey;
  }

  static Schema schema(final String catalog, final String name) {
    return new SchemaReference(catalog, name);
  }

  static LightTable table(final String schemaName, final String name) {
    return new LightTable(schema(null, schemaName), name);
  }

  static LightTableConstraint tableConstraint(
      final LightTable table,
      final String name,
      final TableConstraintType type,
      final String definition,
      final Column... columns) {
    final LightTableConstraint constraint =
        new LightTableConstraint(table, name, type, definition, columns);
    table.addTableConstraint(constraint);
    return constraint;
  }

  static LightTrigger trigger(final LightTable table, final String name) {
    final LightTrigger trigger = new LightTrigger(table, name);
    trigger.withTableQualifiedName();
    table.addTrigger(trigger);
    return trigger;
  }

  private MockMetadata() {
    // Prevent instantiation
  }
}
