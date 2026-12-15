/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.irix.IRIx;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.Column;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ColumnAnnotation;
import schemacrawler.semantic.datatype.ColumnTypes;
import schemacrawler.semantic.datatype.XsdType;

/** Writes one property shape for each column of a table. The node is the column's IRI. */
class ColumnBuilder extends AbstractShapeBuilder {

  private static final Logger LOGGER = Logger.getLogger(ColumnBuilder.class.getName());

  ColumnBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    super(model, iris, identifiers);
  }

  /**
   * Adds a property shape for each column of the table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  void build(final Table table, final Resource tableNode) {
    requireNonNull(table, "No table provided");
    requireNonNull(tableNode, "No table node provided");
    for (final Column column : table.getColumns()) {
      final IRIx columnIri = iris.column(column);
      final Resource node = resource(columnIri);
      tableNode.addProperty(SHACLM.property, node);

      node.addProperty(RDF.type, SHACLM.PropertyShape);
      node.addProperty(SHACLM.path, node);
      node.addProperty(SHACLM.nodeKind, SHACLM.Literal);
      addString(node, SHACLM.name, column.getName());
      addCodeIdentifier(node, column.getName());
      node.addLiteral(SHACLM.order, integer(column.getOrdinalPosition()));
      node.addLiteral(SHACLM.maxCount, integer(1));
      addRequired(node, column);
      addDatatype(node, column);
      addString(node, SHACLM.description, column.getRemarks());
      addString(node, SHACLM.defaultValue, column.getDefaultValue());
      addAnnotations(node, column);
      addExtracted(node, column, ColumnAnnotation.values());
    }
  }

  private void addDatatype(final Resource node, final Column column) {
    final int type = ColumnTypes.javaSqlType(column);
    node.addProperty(SHACLM.datatype, model.createResource(XsdType.valueOf(type).iri()));
    if (XsdType.isFallback(type)) {
      LOGGER.log(
          Level.WARNING,
          "Column <%s> has the type <%s>, which has no XSD datatype; using xsd:string"
              .formatted(column.getFullName(), ColumnTypes.vendorTypeName(column)));
    }
    final int size = column.getSize();
    if (XsdType.isCharacterType(type) && size > 0 && size < Integer.MAX_VALUE) {
      node.addLiteral(SHACLM.maxLength, integer(size));
    }
  }

  private void addRequired(final Resource node, final Column column) {
    if (!column.isNullable()) {
      node.addLiteral(SHACLM.minCount, integer(1));
      node.addProperty(SHACLM.message, "%s is required (NOT NULL)".formatted(column.getName()));
    } else if (column.isPartOfPrimaryKey()) {
      node.addLiteral(SHACLM.minCount, integer(1));
      node.addProperty(SHACLM.message, "%s is required (primary key)".formatted(column.getName()));
    }
  }
}
