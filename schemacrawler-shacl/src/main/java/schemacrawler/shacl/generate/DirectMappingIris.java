/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.jena.irix.IRIx;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;

/**
 * Builds the IRIs that the W3C Direct Mapping gives to tables, columns and foreign keys, with the
 * schema added as a segment of the base IRI. Every name is percent-encoded as the R2RML IRI-safe
 * form (R2RML section 7.3): every character outside the {@code iunreserved} production of RFC 3987
 * is encoded as UTF-8 octets.
 *
 * <ul>
 *   <li>header: {@code <base>}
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
public class DirectMappingIris {

  /** The schema segment of a schema that has no name and no catalog. */
  public static final String BLANK_SCHEMA = "_";

  private static final String HEX = "0123456789ABCDEF";

  /** Percent-encodes every character that is not in the {@code iunreserved} production. */
  private static String encode(final String name) {
    if (name == null) {
      return "";
    }
    final StringBuilder buffer = new StringBuilder(name.length() + 16);
    int index = 0;
    while (index < name.length()) {
      final int codePoint = name.codePointAt(index);
      index += Character.charCount(codePoint);
      if (isUnreserved(codePoint)) {
        buffer.appendCodePoint(codePoint);
      } else {
        final int toEncode =
            Character.isSurrogate((char) codePoint) && codePoint < 0x10000 ? 0xFFFD : codePoint;
        for (final byte b : new String(Character.toChars(toEncode)).getBytes(UTF_8)) {
          buffer.append('%').append(HEX.charAt(b >> 4 & 0xF)).append(HEX.charAt(b & 0xF));
        }
      }
    }
    return buffer.toString();
  }

  /** The {@code ucschar} production of RFC 3987. */
  private static boolean isUcschar(final int codePoint) {
    if (codePoint >= 0xA0 && codePoint <= 0xD7FF
        || codePoint >= 0xF900 && codePoint <= 0xFDCF
        || codePoint >= 0xFDF0 && codePoint <= 0xFFEF) {
      return true;
    }
    if (codePoint >= 0x10000 && codePoint <= 0xDFFFD) {
      // Each plane ends with the two noncharacters U+xFFFE and U+xFFFF
      return (codePoint & 0xFFFF) < 0xFFFE;
    }
    return codePoint >= 0xE1000 && codePoint <= 0xEFFFD && (codePoint & 0xFFFF) < 0xFFFE;
  }

  private static boolean isUnreserved(final int codePoint) {
    if (codePoint < 0x80) {
      return codePoint >= 'a' && codePoint <= 'z'
          || codePoint >= 'A' && codePoint <= 'Z'
          || codePoint >= '0' && codePoint <= '9'
          || codePoint == '-'
          || codePoint == '.'
          || codePoint == '_'
          || codePoint == '~';
    }
    return isUcschar(codePoint);
  }

  private final String base;

  /**
   * Creates the builder for a base IRI.
   *
   * @param baseIri Absolute base IRI; a trailing slash is added when it is missing
   */
  public DirectMappingIris(final String baseIri) {
    requireNonNull(baseIri, "No base IRI provided");
    base = baseIri.endsWith("/") ? baseIri : baseIri + "/";
  }

  /**
   * Gets the IRI of a column, the Direct Mapping literal property.
   *
   * @param column Column, never null
   * @return IRI
   */
  public IRIx column(final Column column) {
    requireNonNull(column, "No column provided");
    return iri(tableText(column.getParent()) + "#" + encode(column.getName()));
  }

  /**
   * Gets the IRI of a foreign key, the Direct Mapping reference property. It is made of the names
   * of the referencing columns in key sequence order, and does not depend on the name of the
   * foreign key.
   *
   * @param foreignKey Foreign key, never null
   * @return IRI
   */
  public IRIx foreignKey(final ForeignKey foreignKey) {
    requireNonNull(foreignKey, "No foreign key provided");
    final List<ColumnReference> references =
        foreignKey.getColumnReferences().stream()
            .sorted(Comparator.comparingInt(ColumnReference::getKeySequence))
            .toList();
    final String columns =
        references.stream()
            .map(reference -> encode(reference.getForeignKeyColumn().getName()))
            .collect(Collectors.joining(";"));
    return iri(tableText(foreignKey.getForeignKeyTable()) + "#ref-" + columns);
  }

  /**
   * Gets the IRI of the header, which is the base IRI.
   *
   * @return IRI
   */
  public IRIx header() {
    return iri(base);
  }

  /**
   * Gets the IRI of a schema, which is the base IRI of the Direct Mapping of that schema.
   *
   * @param schema Schema, never null
   * @return IRI
   */
  public IRIx schema(final Schema schema) {
    requireNonNull(schema, "No schema provided");
    return iri(base + schemaSegment(schema) + "/");
  }

  /**
   * Gets the IRI of a table or view, the Direct Mapping table IRI with the schema added.
   *
   * @param table Table, never null
   * @return IRI
   */
  public IRIx table(final Table table) {
    return iri(tableText(table));
  }

  private IRIx iri(final String text) {
    return IRIx.create(text);
  }

  private String schemaSegment(final Schema schema) {
    if (schema == null) {
      return BLANK_SCHEMA;
    }
    final boolean hasCatalog = !isBlank(schema.getCatalogName());
    final boolean hasSchema = !isBlank(schema.getName());
    if (hasCatalog && hasSchema) {
      return encode(schema.getCatalogName()) + "/" + encode(schema.getName());
    }
    if (hasCatalog) {
      return encode(schema.getCatalogName());
    }
    if (hasSchema) {
      return encode(schema.getName());
    }
    return BLANK_SCHEMA;
  }

  private String tableText(final Table table) {
    requireNonNull(table, "No table provided");
    return base + schemaSegment(table.getSchema()) + "/" + encode(table.getName());
  }
}
