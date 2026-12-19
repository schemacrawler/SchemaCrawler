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
 * Writes a table or view as one node that is both an {@code rdfs:Class} and an {@code
 * sh:NodeShape}, so that every instance of the class is validated against the shape. It then has
 * the {@link TableDetailsContributor}s add the columns, foreign keys, keys and constraints to that
 * node. It is the last level of the catalog, schema and table contributors.
 */
final class TableContributor implements ResourceContributor {

  private final NodeWriter nodeWriter;
  private final DirectMappingIris iris;

  private final Table table;
  private final TableDetailsContributor columns;
  private final TableDetailsContributor foreignKeys;
  private final TableDetailsContributor uniqueness;
  private final TableDetailsContributor constraints;

  /**
   * Creates a contributor, with the contributors of the columns, foreign keys, keys and constraints
   * that it delegates to.
   *
   * @param context Shared model, IRIs and identifiers
   * @param table Table or view
   */
  TableContributor(final ShapeContext context, final Table table) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    iris = context.iris();
    this.table = requireNonNull(table, "No table provided");
    final KeyColumnContributor keyColumns = new KeyColumnContributor(context);
    columns = new ColumnContributor(context);
    foreignKeys = new ForeignKeyContributor(context, keyColumns);
    uniqueness = new UniquenessContributor(context, keyColumns);
    constraints = new ConstraintContributor(context);
  }

  /** Adds the shape of a table or view. */
  @Override
  public void contribute() {
    final Resource node = nodeWriter.resource(iris.table(table));
    node.addProperty(RDF.type, RDFS.Class);
    node.addProperty(RDF.type, SHACLM.NodeShape);
    nodeWriter.addString(node, SHACLM.name, table.getName());
    nodeWriter.addCodeIdentifier(node, table.getName());
    nodeWriter.addString(node, SHACLM.description, table.getRemarks());
    nodeWriter.addExtracted(node, table, TableAnnotation.tableType);
    nodeWriter.addAnnotations(node, table);
    node.addProperty(DCTerms.isPartOf, nodeWriter.resource(iris.schema(table.getSchema())));

    columns.contribute(table, node);
    foreignKeys.contribute(table, node);
    uniqueness.contribute(table, node);
    constraints.contribute(table, node);
  }
}
