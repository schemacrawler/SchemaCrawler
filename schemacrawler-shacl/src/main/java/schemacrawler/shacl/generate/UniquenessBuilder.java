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
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.shacl.annotations.IndexAnnotation;

/**
 * Writes a SHACL-SPARQL uniqueness constraint for the primary key, each unique constraint and each
 * unique index of a table. A column set that appears in several keys gets one constraint, named by
 * the first key, in that order.
 */
public class UniquenessBuilder extends AbstractShapeBuilder {

  /** A key that implies uniqueness. */
  private record Key(DatabaseObject object, String kind, List<? extends Column> columns) {}

  private static final Logger LOGGER = Logger.getLogger(UniquenessBuilder.class.getName());

  private final KeyColumnBuilder keyColumns;

  public UniquenessBuilder(
      final Model model,
      final DirectMappingIris iris,
      final IdentifierAdapter identifiers,
      final KeyColumnBuilder keyColumns) {
    super(model, iris, identifiers);
    this.keyColumns = requireNonNull(keyColumns, "No key columns builder provided");
  }

  /**
   * Adds the uniqueness constraints of a table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  public void build(final Table table, final Resource tableNode) {
    requireNonNull(table, "No table provided");
    requireNonNull(tableNode, "No table node provided");
    final Set<Set<String>> seen = new HashSet<>();
    for (final Key key : keysOf(table)) {
      if (key.columns().isEmpty() || !seen.add(columnIris(key.columns()))) {
        continue;
      }
      addConstraint(table, tableNode, key);
    }
  }

  /**
   * Checks whether the primary key, a unique constraint or a unique index of a table consists of
   * exactly the given columns, in any order.
   *
   * @param table Table
   * @param columns Columns of the table
   * @return True if the columns are a key
   */
  boolean isKey(final Table table, final Collection<? extends Column> columns) {
    requireNonNull(table, "No table provided");
    requireNonNull(columns, "No columns provided");
    final Set<String> columnSet = columnIris(columns);
    return keysOf(table).stream()
        .anyMatch(key -> !key.columns().isEmpty() && columnSet.equals(columnIris(key.columns())));
  }

  private void addConstraint(final Table table, final Resource tableNode, final Key key) {
    final Resource node = identifiedOrAnonymous(key.object());
    addAnnotations(node, key.object());
    if (identifiers.of(key.object()).isEmpty()) {
      LOGGER.log(
          Level.WARNING,
          "A key on table <%s> has no name, so its uniqueness constraint is anonymous"
              .formatted(table.getFullName()));
    } else {
      addNameAndLabel(node, key.object().getName());
    }
    if (key.object() instanceof final Index index) {
      addExtracted(node, index, IndexAnnotation.values());
    }
    node.addProperty(RDF.type, SHACLM.SPARQLConstraint);
    node.addProperty(SHACLM.message, message(key));
    node.addProperty(SHACLM.select, query(table, key));
    tableNode.addProperty(SHACLM.sparql, node);
    keyColumns.keyColumns(node, key.object(), key.columns());
  }

  private Set<String> columnIris(final Collection<? extends Column> columns) {
    return columns.stream()
        .map(column -> iris.column(column).str())
        .collect(Collectors.toCollection(TreeSet::new));
  }

  private List<TableConstraintColumn> constrained(final TableConstraint constraint) {
    return constraint.getConstrainedColumns().stream()
        .sorted(Comparator.comparingInt(TableConstraintColumn::getTableConstraintOrdinalPosition))
        .toList();
  }

  private List<Key> keysOf(final Table table) {
    final List<Key> keys = new ArrayList<>();
    if (table.getPrimaryKey() != null) {
      keys.add(new Key(table.getPrimaryKey(), "primary key", constrained(table.getPrimaryKey())));
    }
    for (final TableConstraint constraint : table.getTableConstraints()) {
      if (constraint.getType() == TableConstraintType.unique) {
        keys.add(new Key(constraint, "unique constraint", constrained(constraint)));
      }
    }
    for (final Index index : table.getIndexes()) {
      if (index.isUnique()) {
        final List<IndexColumn> columns =
            index.getColumns().stream()
                .sorted(Comparator.comparingInt(IndexColumn::getIndexOrdinalPosition))
                .toList();
        keys.add(new Key(index, "unique index", columns));
      }
    }
    return keys;
  }

  private String message(final Key key) {
    final String columns =
        key.columns().stream().map(Column::getName).collect(Collectors.joining(", "));
    final String name = key.object().getName();
    final String named = name == null || name.isBlank() ? "" : " " + name;
    return "The %s%s (%s) must be unique".formatted(key.kind(), named, columns);
  }

  /**
   * Builds the query that selects each instance that shares the values of all key columns with
   * another instance of the same class. Every column must be bound for a row to match, so instances
   * with a NULL in a key column are never compared. Every IRI is percent-encoded, so no name can
   * break out of its angle brackets.
   */
  private String query(final Table table, final Key key) {
    final StringBuilder query = new StringBuilder("SELECT $this WHERE {\n");
    int index = 0;
    for (final Column column : key.columns()) {
      index++;
      query.append("  $this <%s> ?v%d .\n".formatted(iris.column(column).str(), index));
    }
    query.append("  ?other a <%s> .\n".formatted(iris.table(table).str()));
    index = 0;
    for (final Column column : key.columns()) {
      index++;
      query.append("  ?other <%s> ?v%d .\n".formatted(iris.column(column).str(), index));
    }
    query.append("  FILTER ( ?other != $this )\n}");
    return query.toString();
  }
}
