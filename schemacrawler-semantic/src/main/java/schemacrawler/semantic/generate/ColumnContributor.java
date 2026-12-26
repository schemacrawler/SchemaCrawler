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
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ColumnAnnotation;
import schemacrawler.semantic.datatype.ColumnTypes;
import schemacrawler.semantic.datatype.XsdType;

/**
 * Writes one property shape for each column of a table. The node is the column's SchemaCrawler
 * identifier, and its path is the column's Direct Mapping IRI.
 */
final class ColumnContributor implements TableDetailsContributor {

  private static final Logger LOGGER = Logger.getLogger(ColumnContributor.class.getName());

  private final NodeWriter nodeWriter;
  private final Model model;
  private final DirectMappingIris iris;
  private final ShaclShapeIris shapeIris;

  ColumnContributor(final ShapeContext context) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    model = context.model();
    iris = context.iris();
    shapeIris = context.shapeIris();
  }

  /**
   * Adds a property shape for each column of the table, attached to the table's shape.
   *
   * @param table Table
   * @param tableNode Node of the table's shape
   */
  @Override
  public void contribute(final Table table, final Resource tableNode) {
    requireNonNull(table, "No table provided");
    requireNonNull(tableNode, "No table node provided");
    for (final Column column : table.getColumns()) {
      final Resource node = nodeWriter.resource(shapeIris.columnShape(column));
      tableNode.addProperty(SHACLM.property, node);

      node.addProperty(RDF.type, SHACLM.PropertyShape);
      node.addProperty(SHACLM.path, nodeWriter.resource(iris.column(column)));
      node.addProperty(SHACLM.nodeKind, SHACLM.Literal);
      nodeWriter.addString(node, SHACLM.name, column.getName());
      nodeWriter.addCodeIdentifier(node, column.getName());
      node.addLiteral(SHACLM.order, nodeWriter.integer(column.getOrdinalPosition()));
      node.addLiteral(SHACLM.maxCount, nodeWriter.integer(1));
      addRequired(node, column);
      addDatatype(node, column);
      addEnumValues(node, column);
      nodeWriter.addString(node, SHACLM.description, column.getRemarks());
      nodeWriter.addString(node, SHACLM.defaultValue, column.getDefaultValue());
      nodeWriter.addAnnotations(node, column);
      nodeWriter.addExtracted(node, column, ColumnAnnotation.values());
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
      node.addLiteral(SHACLM.maxLength, nodeWriter.integer(size));
    }
  }

  private void addEnumValues(final Resource node, final Column column) {
    final ColumnDataType dataType = column.getColumnDataType();
    if (dataType.isEnumerated()) {
      final List<RDFNode> enumValues =
          dataType.getEnumValues().stream()
              .map(value -> (RDFNode) model.createLiteral(value))
              .toList();
      node.addProperty(SHACLM.in, model.createList(enumValues.iterator()));
    }
  }

  private void addRequired(final Resource node, final Column column) {
    if (!column.isNullable()) {
      node.addLiteral(SHACLM.minCount, nodeWriter.integer(1));
    } else if (column.isPartOfPrimaryKey()) {
      node.addLiteral(SHACLM.minCount, nodeWriter.integer(1));
    }
  }
}
