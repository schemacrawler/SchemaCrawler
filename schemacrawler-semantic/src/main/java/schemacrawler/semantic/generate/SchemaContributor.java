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
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.ObjectAnnotation;

/**
 * Writes a schema as a {@code dcat:Dataset} that has its tables as parts, then calls a {@link
 * TableContributor} for each of those tables. The catalog contributor calls it for each schema that
 * has tables.
 */
final class SchemaContributor extends AbstractShapeContributor implements ResourceContributor {

  private final Schema schema;

  /**
   * Creates a contributor.
   *
   * @param context Shared model, IRIs and identifiers
   * @param schema Schema
   */
  SchemaContributor(final ShapeContext context, final Schema schema) {
    super(context);
    this.schema = requireNonNull(schema, "No schema provided");
  }

  /** Adds the node of a schema. */
  @Override
  public void contribute() {
    final Resource node = resource(iris.schema(schema));
    addString(node, RDFS.label, schema.getFullName());
    addString(node, DCTerms.title, schema.getFullName());
    addString(node, sc(ObjectAnnotation.fullName), schema.getFullName());
    identifiers.of(schema).ifPresent(iri -> addIdentifier(node, iri));
    addObjectType(node, ConceptualObjectType.schema);

    final Collection<Table> tables = catalog.getTables(schema);
    for (final Table table : tables) {
      node.addProperty(DCTerms.hasPart, resource(iris.table(table)));
    }

    for (final Table table : tables) {
      new TableContributor(context, table).contribute();
    }
  }
}
