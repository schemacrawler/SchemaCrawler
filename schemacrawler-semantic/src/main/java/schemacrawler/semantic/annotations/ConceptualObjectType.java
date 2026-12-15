/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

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
 * type of a database object is the value of {@code sc:objectType}. The type holds no Jena types, so
 * loading it never loads Jena.
 */
public enum ConceptualObjectType {
  catalog,
  schema,
  table,
  view,
  column,
  key_column,
  index,
  table_constraint,
  primary_key,
  unique_key,
  check_constraint,
  table_reference,
  foreign_key,
  trigger;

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

  /** Full IRI of the concept. */
  public String iri() {
    return NAMESPACE + name();
  }
}
