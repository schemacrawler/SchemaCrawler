/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.List;
import org.apache.jena.irix.IRIx;
import schemacrawler.schema.Column;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Table;

/**
 * Builds the IRIs of the SHACL shapes of columns, foreign keys and keys. A shape is named from the
 * table and the columns that it describes, and never from the identifier or the name of a key, so a
 * key with no name still has a shape IRI.
 *
 * <ul>
 *   <li>column: {@code <table> #shape:<column>}
 *   <li>foreign key: {@code <table> #shape:ref-<column1>;<column2>}
 *   <li>primary or unique key: {@code <table> #unique:<column1>;<column2>}
 * </ul>
 *
 * A name is always percent-encoded, so no Direct Mapping IRI can have a fragment that starts with
 * {@code shape:} or {@code unique:}. A column named {@code ref-X} and a foreign key on {@code X}
 * share one shape IRI, as they share one Direct Mapping IRI.
 */
final class ShaclShapeIris {

  private final RelationalIriComponents components;

  /**
   * Creates the shape IRIs for a base IRI.
   *
   * @param baseIri Absolute base IRI; a trailing slash is added when it is missing
   */
  ShaclShapeIris(final String baseIri) {
    components = new RelationalIriComponents(baseIri);
  }

  /**
   * Gets the IRI of the property shape of a column.
   *
   * @param column Column, never null
   * @return IRI
   */
  IRIx columnShape(final Column column) {
    requireNonNull(column, "No column provided");
    return components.iri(
        components.tableText(column.getParent()) + "#shape:" + components.encode(column.getName()));
  }

  /**
   * Gets the IRI of the property shape of a foreign key.
   *
   * @param foreignKey Foreign key, never null
   * @return IRI
   */
  IRIx foreignKeyShape(final ForeignKey foreignKey) {
    requireNonNull(foreignKey, "No foreign key provided");
    return components.iri(
        components.tableText(foreignKey.getForeignKeyTable())
            + "#shape:ref-"
            + components.encodedNames(components.referencingColumns(foreignKey)));
  }

  /**
   * Gets the IRI of the uniqueness constraint of a set of columns of a table.
   *
   * @param table Table, never null
   * @param columns Columns of the key, in order
   * @return IRI
   */
  IRIx uniquenessShape(final Table table, final List<? extends Column> columns) {
    requireNonNull(table, "No table provided");
    requireNonNull(columns, "No columns provided");
    return components.iri(
        components.tableText(table) + "#unique:" + components.encodedNames(columns));
  }
}
