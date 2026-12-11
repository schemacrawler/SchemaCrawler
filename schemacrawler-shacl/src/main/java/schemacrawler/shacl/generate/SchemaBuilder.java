/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import java.util.Collection;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

/** Writes each schema as a {@code dcat:Dataset} that has its tables as parts. */
public class SchemaBuilder extends AbstractShapeBuilder {

  private final DirectMappingIris iris;

  public SchemaBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    super(model, identifiers);
    this.iris = iris;
  }

  /**
   * Adds the node of a schema.
   *
   * @param schema Schema
   * @param tables Tables of the schema that are in the catalog
   * @return Node of the schema
   */
  public Resource build(final Schema schema, final Collection<Table> tables) {
    final Resource node = resource(iris.schema(schema));
    node.addProperty(RDF.type, DCAT.Dataset);
    addString(node, RDFS.label, schema.getFullName());
    addString(node, DCTerms.title, schema.getFullName());
    addString(node, sc(ShaclAnnotations.FULL_NAME), schema.getFullName());
    identifiers
        .of(schema)
        .ifPresent(iri -> node.addProperty(sc(ShaclAnnotations.IDENTIFIER), resource(iri)));
    for (final Table table : tables) {
      node.addProperty(DCTerms.hasPart, resource(iris.table(table)));
    }
    return node;
  }
}
