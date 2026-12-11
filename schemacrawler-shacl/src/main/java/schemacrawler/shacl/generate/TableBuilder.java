/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Table;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

/**
 * Writes each table or view as one node that is both an {@code rdfs:Class} and an {@code
 * sh:NodeShape}, so that every instance of the class is validated against the shape, and has the
 * builders of its columns, foreign keys, keys and constraints add their own triples.
 */
public class TableBuilder extends AbstractShapeBuilder {

  private final DirectMappingIris iris;
  private final ColumnBuilder columns;
  private final ForeignKeyBuilder foreignKeys;
  private final UniquenessBuilder uniqueness;
  private final ConstraintBuilder constraints;

  public TableBuilder(
      final Model model,
      final DirectMappingIris iris,
      final IdentifierAdapter identifiers,
      final ColumnBuilder columns,
      final ForeignKeyBuilder foreignKeys,
      final UniquenessBuilder uniqueness,
      final ConstraintBuilder constraints) {
    super(model, identifiers);
    this.iris = iris;
    this.columns = columns;
    this.foreignKeys = foreignKeys;
    this.uniqueness = uniqueness;
    this.constraints = constraints;
  }

  /**
   * Adds the shape of a table or view.
   *
   * @param table Table or view
   */
  public void build(final Table table) {
    final Resource node = resource(iris.table(table));
    node.addProperty(RDF.type, RDFS.Class);
    node.addProperty(RDF.type, SHACLM.NodeShape);
    addString(node, SHACLM.name, table.getName());
    addString(node, SHACLM.description, table.getRemarks());
    node.addProperty(
        sc(ShaclAnnotations.TABLE_TYPE), table.getTableType().isView() ? "view" : "table");
    addString(node, sc(ShaclAnnotations.FULL_NAME), table.getFullName());
    addIdentifier(node, table);
    node.addProperty(DCTerms.isPartOf, resource(iris.schema(table.getSchema())));

    columns.build(table, node);
    foreignKeys.build(table, node);
    uniqueness.build(table, node);
    constraints.build(table, node);
  }
}
