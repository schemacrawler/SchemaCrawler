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
import schemacrawler.utility.identity.IriSafeEncoder;
import schemacrawler.utility.identity.NameEncoder;
import schemacrawler.utility.identity.ObjectIds;
import schemacrawler.utility.identity.SchemaId;
import schemacrawler.utility.identity.TableId;

/**
 * The parts that Direct Mapping IRIs and SHACL shape IRIs are built from, so that the two cannot
 * drift apart: the base IRI, the IRI of a table, the encoding of names, and the order of the
 * referencing columns of a foreign key. Every name is percent-encoded as the R2RML IRI-safe form
 * (R2RML section 7.3) by {@link IriSafeEncoder}.
 */
final class RelationalIriComponents {

  /** The schema segment of a schema that has no name and no catalog. */
  private static final String BLANK_SCHEMA = "_";

  private final String base;
  private final NameEncoder encoder;

  /**
   * Creates the components for a base IRI.
   *
   * @param baseIri Absolute base IRI; a trailing slash is added when it is missing
   */
  RelationalIriComponents(final String baseIri) {
    requireNonNull(baseIri, "No base IRI provided");
    base = baseIri.endsWith("/") ? baseIri : baseIri + "/";
    encoder = new IriSafeEncoder();
  }

  /** Gets the base IRI, which ends with a slash. */
  String base() {
    return base;
  }

  /** Percent-encodes a name. */
  String encode(final String name) {
    return encoder.apply(name);
  }

  /** Encodes the names of columns, and joins them with {@code ;} in list order. */
  String encodedNames(final List<? extends Column> columns) {
    requireNonNull(columns, "No columns provided");
    return columns.stream()
        .map(column -> encode(column.getName()))
        .collect(Collectors.joining(";"));
  }

  IRIx iri(final String text) {
    return IRIx.create(text);
  }

  /** Gets the referencing columns of a foreign key, in key sequence order. */
  List<Column> referencingColumns(final ForeignKey foreignKey) {
    requireNonNull(foreignKey, "No foreign key provided");
    return foreignKey.getColumnReferences().stream()
        .sorted(Comparator.comparingInt(ColumnReference::getKeySequence))
        .<Column>map(ColumnReference::getForeignKeyColumn)
        .toList();
  }

  /** Gets the IRI text of a schema, which is the base IRI of the Direct Mapping of that schema. */
  String schemaText(final SchemaId schema) {
    requireNonNull(schema, "No schema identifier provided");
    return base + schemaSegment(schema) + "/";
  }

  /** Gets the IRI text of a table or view. */
  String tableText(final DatabaseObject table) {
    requireNonNull(table, "No table provided");
    final TableId id =
        ObjectIds.of(table)
            .filter(TableId.class::isInstance)
            .map(TableId.class::cast)
            .orElseThrow(
                () ->
                    new IllegalArgumentException(
                        "No TableId identifier for <%s>".formatted(table)));
    return schemaText(id.schema()) + encode(id.name());
  }

  private String schemaSegment(final SchemaId schema) {
    if (schema.isBlank()) {
      return BLANK_SCHEMA;
    }
    final boolean hasCatalog = !isBlank(schema.catalog());
    final boolean hasSchema = !isBlank(schema.name());
    if (hasCatalog && hasSchema) {
      return encode(schema.catalog()) + "/" + encode(schema.name());
    }
    return encode(hasCatalog ? schema.catalog() : schema.name());
  }
}
