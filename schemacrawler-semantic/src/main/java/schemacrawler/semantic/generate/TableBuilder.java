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
import us.fatehi.utility.Builder;

/**
 * Writes each table or view as one node that is both an {@code rdfs:Class} and an {@code
 * sh:NodeShape}, so that every instance of the class is validated against the shape, and has the
 * builders of its columns, foreign keys, keys and constraints add their own triples.
 */
class TableBuilder extends AbstractShapeBuilder implements Builder<Resource> {

  private final Table table;
  private final ColumnBuilder columns;
  private final ForeignKeyBuilder foreignKeys;
  private final UniquenessBuilder uniqueness;
  private final ConstraintBuilder constraints;

  /**
   * Creates a builder, with the builders of the columns, foreign keys, keys and constraints that it
   * delegates to.
   *
   * @param context Shared model, IRIs and identifiers
   * @param table Table or view
   */
  TableBuilder(final ShapeContext context, final Table table) {
    super(context);
    this.table = requireNonNull(table, "No table provided");
    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(context);
    columns = new ColumnBuilder(context);
    foreignKeys = new ForeignKeyBuilder(context, keyColumns);
    uniqueness = new UniquenessBuilder(context, keyColumns);
    constraints = new ConstraintBuilder(context);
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

    columns.addProperties(table, node);
    foreignKeys.addProperties(table, node);
    uniqueness.addProperties(table, node);
    constraints.addProperties(table, node);
    return node;
  }
}
