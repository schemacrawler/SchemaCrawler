/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.sql.JDBCType;
import java.util.ArrayList;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.IndexType;
import schemacrawler.schema.JavaSqlType;
import schemacrawler.schema.JavaSqlTypeGroup;
import schemacrawler.schema.PartialDatabaseObject;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.schemacrawler.exceptions.NotLoadedException;

/** Builds small metadata objects for the builder tests. */
final class MockMetadata {

  static final String BASE = "https://example.org/db/";

  static Column column(
      final Table table, final String name, final JDBCType type, final boolean nullable) {
    final List<Column> columns = table.getColumns();
    final Column column = mock(Column.class);
    final Schema schema = table.getSchema();
    final String fullName = table.getFullName() + "." + name;
    when(column.getName()).thenReturn(name);
    when(column.getFullName()).thenReturn(fullName);
    when(column.getSchema()).thenReturn(schema);
    when(column.getParent()).thenReturn(table);
    when(column.getOrdinalPosition()).thenReturn(columns.size() + 1);
    when(column.isNullable()).thenReturn(nullable);
    final ColumnDataType dataType = dataType(type);
    when(column.getColumnDataType()).thenReturn(dataType);
    columns.add(column);
    return column;
  }

  static ColumnDataType dataType(final JDBCType type) {
    final ColumnDataType dataType = mock(ColumnDataType.class);
    when(dataType.getName()).thenReturn(type.getName());
    when(dataType.getJavaSqlType())
        .thenReturn(
            new JavaSqlType(
                type, Object.class, JavaSqlTypeGroup.valueOf(type.getVendorTypeNumber())));
    return dataType;
  }

  static ForeignKey foreignKey(
      final Table table,
      final String name,
      final Table referenced,
      final Column from,
      final Column to) {
    return foreignKey(table, name, referenced, new Column[][] {{from, to}});
  }

  static ForeignKey foreignKey(
      final Table table, final String name, final Table referenced, final Column[][] pairs) {
    final ForeignKey foreignKey = mock(ForeignKey.class);
    final List<ColumnReference> references = new ArrayList<>();
    int sequence = 0;
    for (final Column[] pair : pairs) {
      sequence++;
      final ColumnReference reference = mock(ColumnReference.class);
      when(reference.getForeignKeyColumn()).thenReturn(pair[0]);
      when(reference.getPrimaryKeyColumn()).thenReturn(pair[1]);
      when(reference.getKeySequence()).thenReturn(sequence);
      references.add(reference);
    }
    when(foreignKey.getName()).thenReturn(name);
    final String fullName = name == null ? "" : table.getFullName() + "." + name;
    when(foreignKey.getFullName()).thenReturn(fullName);
    when(foreignKey.getParent()).thenReturn(table);
    final Schema foreignKeySchema = table.getSchema();
    when(foreignKey.getSchema()).thenReturn(foreignKeySchema);
    when(foreignKey.getForeignKeyTable()).thenReturn(table);
    when(foreignKey.getPrimaryKeyTable()).thenReturn(referenced);
    when(foreignKey.getColumnReferences()).thenReturn(references);
    table.getImportedForeignKeys().add(foreignKey);
    return foreignKey;
  }

  static Index index(
      final Table table, final String name, final boolean unique, final Column... columns) {
    final Index index = mock(Index.class);
    when(index.getIndexType()).thenReturn(IndexType.hashed);
    final List<IndexColumn> indexColumns = new ArrayList<>();
    int position = 0;
    for (final Column column : columns) {
      position++;
      final IndexColumn indexColumn = mock(IndexColumn.class);
      final String columnName = column.getName();
      when(indexColumn.getName()).thenReturn(columnName);
      when(indexColumn.getParent()).thenReturn(table);
      when(indexColumn.getIndexOrdinalPosition()).thenReturn(position);
      indexColumns.add(indexColumn);
    }
    when(index.getName()).thenReturn(name);
    final String indexFullName = name == null ? "" : table.getFullName() + "." + name;
    when(index.getFullName()).thenReturn(indexFullName);
    when(index.getParent()).thenReturn(table);
    final Schema indexSchema = table.getSchema();
    when(index.getSchema()).thenReturn(indexSchema);
    when(index.isUnique()).thenReturn(unique);
    when(index.getColumns()).thenReturn(indexColumns);
    table.getIndexes().add(index);
    return index;
  }

  static Model model() {
    return ModelFactory.createDefaultModel();
  }

  static PrimaryKey primaryKey(final Table table, final String name, final Column... columns) {
    final PrimaryKey primaryKey = mock(PrimaryKey.class);
    when(primaryKey.getName()).thenReturn(name);
    final String keyFullName = table.getFullName() + "." + name;
    final Schema keySchema = table.getSchema();
    when(primaryKey.getFullName()).thenReturn(keyFullName);
    when(primaryKey.getParent()).thenReturn(table);
    when(primaryKey.getSchema()).thenReturn(keySchema);
    when(primaryKey.getType()).thenReturn(TableConstraintType.primary_key);
    final List<TableConstraintColumn> constrained = constrained(columns);
    when(primaryKey.getConstrainedColumns()).thenReturn(constrained);
    when(table.getPrimaryKey()).thenReturn(primaryKey);
    for (final Column column : columns) {
      when(column.isPartOfPrimaryKey()).thenReturn(true);
    }
    return primaryKey;
  }

  static Schema schema(final String catalog, final String name) {
    return new SchemaReference(catalog, name);
  }

  /**
   * Creates a table that is not fully loaded, as for a table that a limit rule excluded but that a
   * foreign key references. Asking it for its primary key fails, as it does for a real one.
   */
  static Table partialTable(final String schemaName, final String name) {
    final Table table =
        mock(Table.class, withSettings().extraInterfaces(PartialDatabaseObject.class));
    stub(table, schemaName, name);
    // The exception reads the name of the table, so it is created after the table is stubbed
    final NotLoadedException notLoaded = new NotLoadedException((PartialDatabaseObject) table);
    when(table.getPrimaryKey()).thenThrow(notLoaded);
    return table;
  }

  static Table table(final String schemaName, final String name) {
    return stub(mock(Table.class), schemaName, name);
  }

  private static Table stub(final Table table, final String schemaName, final String name) {
    final Schema schema = schema(null, schemaName);
    when(table.getName()).thenReturn(name);
    when(table.getFullName()).thenReturn(schemaName + "." + name);
    when(table.getSchema()).thenReturn(schema);
    when(table.getTableType()).thenReturn(new TableType("table"));
    when(table.getColumns()).thenReturn(new ArrayList<>());
    when(table.getImportedForeignKeys()).thenReturn(new ArrayList<>());
    when(table.getIndexes()).thenReturn(new ArrayList<>());
    when(table.getTableConstraints()).thenReturn(new ArrayList<>());
    when(table.getTriggers()).thenReturn(new ArrayList<>());
    return table;
  }

  static TableConstraint tableConstraint(
      final Table table,
      final String name,
      final TableConstraintType type,
      final String definition,
      final Column... columns) {
    final TableConstraint constraint = mock(TableConstraint.class);
    when(constraint.getName()).thenReturn(name);
    final String constraintFullName = name == null ? "" : table.getFullName() + "." + name;
    when(constraint.getFullName()).thenReturn(constraintFullName);
    when(constraint.getParent()).thenReturn(table);
    final Schema constraintSchema = table.getSchema();
    when(constraint.getSchema()).thenReturn(constraintSchema);
    when(constraint.getType()).thenReturn(type);
    when(constraint.hasDefinition()).thenReturn(definition != null);
    when(constraint.getDefinition()).thenReturn(definition);
    final List<TableConstraintColumn> constrained = constrained(columns);
    when(constraint.getConstrainedColumns()).thenReturn(constrained);
    table.getTableConstraints().add(constraint);
    return constraint;
  }

  static Trigger trigger(final Table table, final String name) {
    final Trigger trigger = mock(Trigger.class);
    when(trigger.getName()).thenReturn(name);
    final String triggerFullName = table.getFullName() + "." + name;
    final Schema triggerSchema = table.getSchema();
    when(trigger.getFullName()).thenReturn(triggerFullName);
    when(trigger.getParent()).thenReturn(table);
    when(trigger.getSchema()).thenReturn(triggerSchema);
    table.getTriggers().add(trigger);
    return trigger;
  }

  private static List<TableConstraintColumn> constrained(final Column[] columns) {
    final List<TableConstraintColumn> constrained = new ArrayList<>();
    int position = 0;
    for (final Column column : columns) {
      position++;
      final TableConstraintColumn constraintColumn = mock(TableConstraintColumn.class);
      final String columnName = column.getName();
      when(constraintColumn.getName()).thenReturn(columnName);
      final Table parent = column.getParent();
      when(constraintColumn.getParent()).thenReturn(parent);
      when(constraintColumn.getTableConstraintOrdinalPosition()).thenReturn(position);
      constrained.add(constraintColumn);
    }
    return constrained;
  }

  private MockMetadata() {
    // Prevent instantiation
  }
}
