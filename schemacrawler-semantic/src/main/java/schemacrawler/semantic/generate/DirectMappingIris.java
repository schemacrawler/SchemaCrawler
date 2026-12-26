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

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.jena.irix.IRIx;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.utility.identity.ColumnId;
import schemacrawler.utility.identity.IriSafeEncoder;
import schemacrawler.utility.identity.NameEncoder;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;
import schemacrawler.utility.identity.SchemaId;
import schemacrawler.utility.identity.TableId;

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

  /** The schema segment of a schema that has no name and no catalog. */
  private static final String BLANK_SCHEMA = "_";

  private final String base;
  private final NameEncoder encoder;

  /**
   * Creates the Direct Mapping IRIs for a base IRI.
   *
   * @param baseIri Absolute base IRI; a trailing slash is added when it is missing
   */
  DirectMappingIris(final String baseIri) {
    requireNonNull(baseIri, "No base IRI provided");
    base = baseIri.endsWith("/") ? baseIri : baseIri + "/";
    encoder = new IriSafeEncoder();
  }

  /**
   * Gets the IRI of the catalog node, which is the base IRI.
   *
   * @return IRI
   */
  IRIx catalog() {
    return iri(base);
  }

  /**
   * Gets the IRI of a column, the Direct Mapping literal property.
   *
   * @param column Column, never null
   * @return IRI
   */
  IRIx column(final Column column) {
    requireNonNull(column, "No column provided");
    // Key columns of constraints and indexes are columns too, but have no column
    // identifier
    // of their own, so the identifier is made from the table and the name
    final TableId table = identifier(column.getParent(), TableId.class);
    return column(new ColumnId(table, column.getName()));
  }

  /**
   * Gets the IRI of the property shape of a column. It is not the column's own IRI, which is the
   * path of the shape and a predicate of the data.
   *
   * @param column Column, never null
   * @return IRI
   */
  IRIx columnShape(final Column column) {
    return linkShape(column(column).str());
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
    // The IRI does not depend on the name, so a foreign key with no name still has
    // one
    final TableId table = identifier(foreignKey.getForeignKeyTable(), TableId.class);
    final List<ColumnId> columns =
        foreignKey.getColumnReferences().stream()
            .sorted(Comparator.comparingInt(ColumnReference::getKeySequence))
            .map(reference -> new ColumnId(table, reference.getForeignKeyColumn().getName()))
            .toList();
    return link(table, columns);
  }

  /**
   * Gets the IRI of the property shape that has a column or link IRI as its path. A name is always
   * percent-encoded, so no column or link IRI can have a fragment that starts with {@code shape:}.
   *
   * @param path Column or link IRI, never null
   * @return IRI
   */
  IRIx linkShape(final String path) {
    requireNonNull(path, "No path provided");
    // The base IRI may have a fragment marker of its own, so split at the last one
    final int fragment = path.lastIndexOf('#') + 1;
    return iri(path.substring(0, fragment) + "shape:" + path.substring(fragment));
  }

  /**
   * Gets the IRI of a schema, which is the base IRI of the Direct Mapping of that schema.
   *
   * @param schema Schema, never null
   * @return IRI
   */
  IRIx schema(final Schema schema) {
    requireNonNull(schema, "No schema provided");
    return schema(schemaId(schema));
  }

  /**
   * Gets the IRI of a table or view, the Direct Mapping table IRI with the schema added.
   *
   * @param table Table, never null
   * @return IRI
   */
  IRIx table(final Table table) {
    requireNonNull(table, "No table provided");
    return table(identifier(table, TableId.class));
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
    final String names =
        columns.stream()
            .map(column -> encoder.apply(column.getName()))
            .collect(Collectors.joining(";"));
    return iri(table(table).str() + "#unique:" + names);
  }

  /**
   * Gets the IRI of a column, the Direct Mapping literal property.
   *
   * @param column Column identifier, never null
   * @return IRI
   */
  private IRIx column(final ColumnId column) {
    requireNonNull(column, "No column identifier provided");
    return iri(tableText(column.table()) + "#" + encoder.apply(column.name()));
  }

  private <T extends ObjectId> T identifier(final DatabaseObject object, final Class<T> type) {
    return ObjectIds.of(object)
        .filter(type::isInstance)
        .map(type::cast)
        .orElseThrow(
            () ->
                new IllegalArgumentException(
                    "No %s identifier for <%s>".formatted(type.getSimpleName(), object)));
  }

  private IRIx iri(final String text) {
    return IRIx.create(text);
  }

  private IRIx link(final TableId table, final List<ColumnId> columns) {
    final String names =
        columns.stream()
            .map(column -> encoder.apply(column.name()))
            .collect(Collectors.joining(";"));
    return iri(tableText(table) + "#ref-" + names);
  }

  /**
   * Gets the IRI of a schema, which is the base IRI of the Direct Mapping of that schema.
   *
   * @param schema Schema identifier, never null
   * @return IRI
   */
  private IRIx schema(final SchemaId schema) {
    requireNonNull(schema, "No schema identifier provided");
    return iri(base + schemaSegment(schema) + "/");
  }

  private SchemaId schemaId(final Schema schema) {
    if (isBlank(schema.getCatalogName()) && isBlank(schema.getName())) {
      return SchemaId.NO_SCHEMA;
    }
    return new SchemaId(schema.getCatalogName(), schema.getName());
  }

  private String schemaSegment(final SchemaId schema) {
    if (schema.isBlank()) {
      return BLANK_SCHEMA;
    }
    final boolean hasCatalog = !isBlank(schema.catalog());
    final boolean hasSchema = !isBlank(schema.name());
    if (hasCatalog && hasSchema) {
      return encoder.apply(schema.catalog()) + "/" + encoder.apply(schema.name());
    }
    return encoder.apply(hasCatalog ? schema.catalog() : schema.name());
  }

  /**
   * Gets the IRI of a table or view, the Direct Mapping table IRI with the schema added.
   *
   * @param table Table identifier, never null
   * @return IRI
   */
  private IRIx table(final TableId table) {
    requireNonNull(table, "No table identifier provided");
    return iri(tableText(table));
  }

  private String tableText(final TableId table) {
    return base + schemaSegment(table.schema()) + "/" + encoder.apply(table.name());
  }
}
