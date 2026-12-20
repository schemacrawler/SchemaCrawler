/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import java.util.List;
import java.util.Optional;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.Trigger;

/**
 * The object types of the SchemaCrawler concept scheme, which the constants name. The most specific
 * type of a database object is the value of {@code sc:objectType}. The type is also the single
 * source of the concept scheme: each constant carries its labels, its definition and its broader
 * concept, and {@link #related()} gives the related concepts. The type holds no Jena types, so
 * loading it never loads Jena.
 */
public enum ConceptualObjectType {
  catalog("The top-level namespace of a relational database, grouping its schemas."),
  schema(
      "A named namespace within a catalog that groups tables, views and other database objects."),
  table(
      "A collection of rows with a fixed set of typed columns, in a schema of a relational"
          + " database."),
  view(
      table,
      "view",
      List.of("viewed table"),
      "A named, stored query in a relational database that presents its result as a virtual"
          + " table."),
  column("A named, typed attribute of a table or view, holding one value for each row."),
  key_column(
      column,
      "A column that takes part in a key, at a given position within that key. This is a"
          + " SchemaCrawler term, not defined by ISO/IEC 9075."),
  index(
      """
      A database structure over one or more columns of a table that speeds up lookup and may\
       enforce uniqueness. This term is not defined by ISO/IEC 9075, and its behavior is\
       implementation-defined.\
      """),
  table_constraint("A rule declared on a table that the rows must satisfy."),
  primary_key(
      table_constraint,
      "primary key constraint",
      List.of(),
      "A primary key constraint: a table constraint that names the column or columns whose values"
          + " uniquely identify each row of a table and are never null."),
  unique_key(
      table_constraint,
      "unique constraint",
      List.of("unique key"),
      "A unique constraint: a table constraint that requires the values of one or more columns to"
          + " be distinct across the rows of a table."),
  check_constraint(
      table_constraint,
      "check constraint",
      List.of(),
      "A table constraint that requires every row of a table to satisfy a stated condition."),
  table_reference(
      """
      A rule that ties the values of one or more columns in a table to the key columns of a\
       referenced table, whether declared in the relational database or inferred. This is\
       a SchemaCrawler term, not defined by ISO/IEC 9075.\
      """),
  foreign_key(
      table_reference,
      "referential constraint",
      List.of("foreign key constraint"),
      "A table constraint that requires the values of one or more columns to match the values of a"
          + " unique or primary key of a referenced table."),
  trigger(
      "A named procedure that a relational database runs automatically when rows of a table are"
          + " inserted, updated or deleted.");

  /** Namespace of the concept scheme, which is also the IRI of the scheme itself. */
  public static final String NAMESPACE = "https://www.schemacrawler.com/ns/concept#";

  /** Preferred prefix of the namespace. */
  public static final String PREFIX = "scc";

  /**
   * Finds the most specific object type of a database object. A constraint or a table reference of
   * a kind that SchemaCrawler does not know gets the general type. The types of a schema, the
   * catalog and a key column are not found here, since none of them is a database object.
   *
   * @param object Database object
   * @return Object type, or empty when the object is of no known kind
   */
  public static Optional<ConceptualObjectType> of(final DatabaseObject object) {
    if (object instanceof final Table tableObject) {
      return Optional.of(tableObject.getTableType().isView() ? view : table);
    }
    if (object instanceof Column) {
      return Optional.of(column);
    }
    if (object instanceof Index) {
      return Optional.of(index);
    }
    // A table reference is also a table constraint, so it has to be checked first
    if (object instanceof ForeignKey) {
      return Optional.of(foreign_key);
    }
    if (object instanceof TableReference) {
      return Optional.of(table_reference);
    }
    if (object instanceof final TableConstraint constraint) {
      return Optional.of(ofConstraint(constraint));
    }
    if (object instanceof Trigger) {
      return Optional.of(trigger);
    }
    return Optional.empty();
  }

  private static ConceptualObjectType ofConstraint(final TableConstraint constraint) {
    final TableConstraintType constraintType = constraint.getType();
    if (constraintType == null) {
      return table_constraint;
    }
    return switch (constraintType) {
      case primary_key -> primary_key;
      case unique, alternate_key -> unique_key;
      case check -> check_constraint;
      default -> table_constraint;
    };
  }

  private final ConceptualObjectType broader;
  private final String preferredLabel;

  private final List<String> alternateLabels;

  private final String definition;

  ConceptualObjectType(final ConceptualObjectType broader, final String definition) {
    this(broader, null, List.of(), definition);
  }

  ConceptualObjectType(
      final ConceptualObjectType broader,
      final String preferredLabel,
      final List<String> alternateLabels,
      final String definition) {
    this.broader = broader;
    this.preferredLabel = preferredLabel == null ? name().replace('_', ' ') : preferredLabel;
    this.alternateLabels = List.copyOf(alternateLabels);
    this.definition = definition;
  }

  ConceptualObjectType(final String definition) {
    this(null, null, List.of(), definition);
  }

  /**
   * Alternate labels of the concept, such as the object type name when it is not the preferred
   * label.
   *
   * @return Alternate labels, possibly empty
   */
  public List<String> alternateLabels() {
    return alternateLabels;
  }

  /**
   * Broader concept, which is the parent in the hierarchy.
   *
   * @return Broader concept, or empty for a top concept
   */
  public Optional<ConceptualObjectType> broader() {
    return Optional.ofNullable(broader);
  }

  /**
   * Definition of the concept, in English.
   *
   * @return Definition
   */
  public String definition() {
    return definition;
  }

  /** Full IRI of the concept. */
  public String iri() {
    return NAMESPACE + name();
  }

  /**
   * Whether the concept is a top concept of the scheme, which means it has no broader concept.
   *
   * @return True for a top concept
   */
  public boolean isTopConcept() {
    return broader == null;
  }

  /**
   * Preferred label of the concept: the ISO/IEC 9075 term where there is one, otherwise the object
   * type name.
   *
   * @return Preferred label
   */
  public String preferredLabel() {
    return preferredLabel;
  }

  /**
   * Concepts that are related to this one, in the order they are written. The relation is not
   * symmetric.
   *
   * @return Related concepts, possibly empty
   */
  public List<ConceptualObjectType> related() {
    return switch (this) {
      case catalog -> List.of(schema);
      case schema -> List.of(table);
      case table -> List.of(column, index, trigger);
      case key_column -> List.of(primary_key, unique_key, foreign_key);
      default -> List.of();
    };
  }
}
