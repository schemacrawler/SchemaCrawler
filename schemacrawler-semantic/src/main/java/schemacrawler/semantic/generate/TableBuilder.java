/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.TableAnnotation;

/**
 * Writes each table or view as one node that is both an {@code rdfs:Class} and an {@code
 * sh:NodeShape}, so that every instance of the class is validated against the shape, and has
 * contributors add its columns, foreign keys, keys and constraints.
 */
class TableBuilder extends AbstractShapeBuilder implements ResourceBuilder {

  private final Table table;
  private final TableShapeContributor columns;
  private final TableShapeContributor foreignKeys;
  private final TableShapeContributor uniqueness;
  private final TableShapeContributor constraints;

  /**
   * Creates a builder, with the contributors of the columns, foreign keys, keys and constraints
   * that it delegates to.
   *
   * @param context Shared model, IRIs and identifiers
   * @param table Table or view
   */
  TableBuilder(final ShapeContext context, final Table table) {
    super(context);
    this.table = requireNonNull(table, "No table provided");
    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(context);
    columns = new ColumnContributor(context);
    foreignKeys = new ForeignKeyContributor(context, keyColumns);
    uniqueness = new UniquenessContributor(context, keyColumns);
    constraints = new ConstraintContributor(context);
  }

  /**
   * Adds the shape of a table or view.
   *
   * @return Node of the table
   */
  @Override
  public Resource build() {
    final Resource node = resource(iris.table(table));
    node.addProperty(RDF.type, RDFS.Class);
    node.addProperty(RDF.type, SHACLM.NodeShape);
    addString(node, SHACLM.name, table.getName());
    addCodeIdentifier(node, table.getName());
    addString(node, SHACLM.description, table.getRemarks());
    addExtracted(node, table, TableAnnotation.tableType);
    addAnnotations(node, table);
    node.addProperty(DCTerms.isPartOf, resource(iris.schema(table.getSchema())));

    columns.contribute(table, node);
    foreignKeys.contribute(table, node);
    uniqueness.contribute(table, node);
    constraints.contribute(table, node);
    return node;
  }
}
