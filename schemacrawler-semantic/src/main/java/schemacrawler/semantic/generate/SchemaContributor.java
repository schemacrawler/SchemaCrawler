/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.Collection;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.ObjectAnnotation;

/**
 * Writes a schema node with its tables as parts. It writes no table shape, since the {@link
 * ShapesFacetBuilder} runs a {@link TableContributor} for each table.
 */
final class SchemaContributor implements ResourceContributor {

  private final NodeWriter nodeWriter;
  private final Catalog catalog;
  private final DirectMappingIris iris;
  private final IdentifierAdapter identifiers;

  private final Schema schema;

  /**
   * Creates a contributor.
   *
   * @param context Shared catalog, model, IRIs and identifiers
   * @param schema Schema
   */
  SchemaContributor(final ShapeContext context, final Schema schema) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    catalog = context.catalog();
    iris = context.iris();
    identifiers = context.identifiers();
    this.schema = requireNonNull(schema, "No schema provided");
  }

  /** Adds the node of a schema. */
  @Override
  public void contribute() {
    final Resource node = nodeWriter.resource(iris.schema(schema));
    nodeWriter.addString(node, RDFS.label, schema.getFullName());
    nodeWriter.addString(node, DCTerms.title, schema.getFullName());
    nodeWriter.addString(node, nodeWriter.sc(ObjectAnnotation.fullName), schema.getFullName());
    identifiers.of(schema).ifPresent(iri -> nodeWriter.addIdentifier(node, iri));
    nodeWriter.addObjectType(node, ConceptualObjectType.schema);

    final Collection<Table> tables = catalog.getTables(schema);
    for (final Table table : tables) {
      node.addProperty(DCTerms.hasPart, nodeWriter.resource(iris.table(table)));
    }
  }
}
