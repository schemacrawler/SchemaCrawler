/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import org.apache.jena.irix.IRIx;
import schemacrawler.schema.Column;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.utility.identity.IriSafeEncoder;
import schemacrawler.utility.identity.ObjectIds;
import schemacrawler.utility.identity.SchemaId;

/**
 * Builds the IRIs that the W3C Direct Mapping gives to tables, columns and foreign keys, with the
 * schema added as a segment of the base IRI. The IRIs are built from the same identifier records as
 * the SchemaCrawler identifiers ({@link ObjectIds}), so both families name an object by the same
 * constituent names. Every name is percent-encoded as the R2RML IRI-safe form (R2RML section 7.3)
 * by {@link IriSafeEncoder}.
 *
 * <ul>
 *   <li>catalog: {@code <base>}
 *   <li>schema: {@code <base><schema segment>/}
 *   <li>table: {@code <base><schema segment>/ <table> }
 *   <li>column: {@code <table> #<column>}
 *   <li>foreign key: {@code <table> #ref-<column1>;<column2>}
 * </ul>
 *
 * The schema segment is {@code <catalog>/<schema>} when the schema has both a catalog and a name,
 * the one that exists when it has only one, and {@code _} when it has neither. The names are used
 * as they are, never in the quoted form of {@code getFullName()}.
 */
final class DirectMappingIris {

  private final RelationalIriComponents components;

  /**
   * Creates the Direct Mapping IRIs for a base IRI.
   *
   * @param baseIri Absolute base IRI; a trailing slash is added when it is missing
   */
  DirectMappingIris(final String baseIri) {
    components = new RelationalIriComponents(baseIri);
  }

  /**
   * Gets the IRI of the catalog node, which is the base IRI.
   *
   * @return IRI
   */
  IRIx catalog() {
    return components.iri(components.base());
  }

  /**
   * Gets the IRI of a column, the Direct Mapping literal property.
   *
   * @param column Column, never null
   * @return IRI
   */
  IRIx column(final Column column) {
    requireNonNull(column, "No column provided");
    // Key columns of constraints and indexes are columns too, so the IRI is made
    // from the table and the name
    return components.iri(
        components.tableText(column.getParent()) + "#" + components.encode(column.getName()));
  }

  /**
   * Gets the IRI of a foreign key, the Direct Mapping reference property. It is made of the names
   * of the referencing columns in key sequence order, and does not depend on the name of the
   * foreign key.
   *
   * @param foreignKey Foreign key, never null
   * @return IRI
   */
  IRIx foreignKey(final ForeignKey foreignKey) {
    requireNonNull(foreignKey, "No foreign key provided");
    return components.iri(
        components.tableText(foreignKey.getForeignKeyTable())
            + "#ref-"
            + components.encodedNames(components.referencingColumns(foreignKey)));
  }

  /**
   * Gets the IRI of a schema, which is the base IRI of the Direct Mapping of that schema.
   *
   * @param schema Schema, never null
   * @return IRI
   */
  IRIx schema(final Schema schema) {
    requireNonNull(schema, "No schema provided");
    return components.iri(components.schemaText(schemaId(schema)));
  }

  /**
   * Gets the IRI of a table or view, the Direct Mapping table IRI with the schema added.
   *
   * @param table Table, never null
   * @return IRI
   */
  IRIx table(final Table table) {
    requireNonNull(table, "No table provided");
    return components.iri(components.tableText(table));
  }

  private SchemaId schemaId(final Schema schema) {
    if (isBlank(schema.getCatalogName()) && isBlank(schema.getName())) {
      return SchemaId.NO_SCHEMA;
    }
    return new SchemaId(schema.getCatalogName(), schema.getName());
  }
}
