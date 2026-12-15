/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.TableAnnotation;

/**
 * Writes each table or view as one node that is both an {@code rdfs:Class} and an {@code
 * sh:NodeShape}, so that every instance of the class is validated against the shape, and has the
 * builders of its columns, foreign keys, keys and constraints add their own triples.
 */
class TableBuilder extends AbstractShapeBuilder {

  private final ColumnBuilder columns;
  private final ForeignKeyBuilder foreignKeys;
  private final UniquenessBuilder uniqueness;
  private final ConstraintBuilder constraints;

  TableBuilder(
      final Model model,
      final DirectMappingIris iris,
      final IdentifierAdapter identifiers,
      final ColumnBuilder columns,
      final ForeignKeyBuilder foreignKeys,
      final UniquenessBuilder uniqueness,
      final ConstraintBuilder constraints) {
    super(model, iris, identifiers);
    this.columns = requireNonNull(columns, "No columns builder provided");
    this.foreignKeys = requireNonNull(foreignKeys, "No foreign keys builder provided");
    this.uniqueness = requireNonNull(uniqueness, "No uniqueness builder provided");
    this.constraints = requireNonNull(constraints, "No constraints builder provided");
  }

  /**
   * Adds the shape of a table or view.
   *
   * @param table Table or view
   */
  void build(final Table table) {
    requireNonNull(table, "No table provided");
    final Resource node = resource(iris.table(table));
    node.addProperty(RDF.type, RDFS.Class);
    node.addProperty(RDF.type, SHACLM.NodeShape);
    addString(node, SHACLM.name, table.getName());
    addCodeIdentifier(node, table.getName());
    addString(node, SHACLM.description, table.getRemarks());
    addExtracted(node, table, TableAnnotation.tableType);
    addAnnotations(node, table);
    node.addProperty(DCTerms.isPartOf, resource(iris.schema(table.getSchema())));

    columns.build(table, node);
    foreignKeys.build(table, node);
    uniqueness.build(table, node);
    constraints.build(table, node);
  }
}
