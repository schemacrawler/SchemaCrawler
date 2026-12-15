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
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import us.fatehi.utility.Builder;

/** Writes each schema as a {@code dcat:Dataset} that has its tables as parts. */
class SchemaBuilder extends AbstractShapeBuilder implements Builder<Resource> {

  private final Schema schema;
  private final Collection<Table> tables;

  /**
   * Creates a builder.
   *
   * @param context Shared model, IRIs and identifiers
   * @param schema Schema
   * @param tables Tables of the schema that are in the catalog
   */
  SchemaBuilder(final ShapeContext context, final Schema schema, final Collection<Table> tables) {
    super(context);
    this.schema = requireNonNull(schema, "No schema provided");
    this.tables = requireNonNull(tables, "No tables provided");
  }

  /**
   * Adds the node of a schema.
   *
   * @return Node of the schema
   */
  @Override
  public Resource build() {
    final Resource node = resource(iris.schema(schema));
    node.addProperty(RDF.type, DCAT.Dataset);
    addString(node, RDFS.label, schema.getFullName());
    addString(node, DCTerms.title, schema.getFullName());
    addString(node, sc(ObjectAnnotation.fullName), schema.getFullName());
    identifiers.of(schema).ifPresent(iri -> addIdentifier(node, iri));
    addObjectType(node, ConceptualObjectType.schema);
    for (final Table table : tables) {
      node.addProperty(DCTerms.hasPart, resource(iris.table(table)));
    }
    return node;
  }
}
