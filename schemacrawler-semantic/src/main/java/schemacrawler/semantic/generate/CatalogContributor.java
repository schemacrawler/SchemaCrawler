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
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.semantic.annotations.CatalogAnnotation;
import schemacrawler.semantic.annotations.ConceptualObjectType;

/**
 * Writes the catalog node of the database, which is both an {@code owl:Ontology} and a {@code
 * dcat:Catalog}, with the schemas that have tables as its parts. It writes no schema node, since
 * the {@link ShapesFacetBuilder} runs a {@link SchemaContributor} for each schema. It has no
 * generation timestamp.
 */
final class CatalogContributor implements ResourceContributor {

  private final NodeWriter nodeWriter;
  private final Catalog catalog;
  private final DirectMappingIris iris;

  /**
   * Creates a contributor.
   *
   * @param context Shared catalog, model, IRIs and identifiers
   */
  CatalogContributor(final ShapeContext context) {
    requireNonNull(context, "No context provided");
    nodeWriter = new NodeWriter(context);
    catalog = context.catalog();
    iris = context.iris();
  }

  /** Adds the catalog node. */
  @Override
  public void contribute() {
    final String title = catalog.getCrawlInfo().getTitle();
    final Resource node = nodeWriter.resource(iris.catalog());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    nodeWriter.addString(node, RDFS.label, title);
    nodeWriter.addString(node, DCTerms.title, title);
    nodeWriter.addExtracted(node, catalog, CatalogAnnotation.values());
    nodeWriter.addObjectType(node, ConceptualObjectType.catalog);

    for (final Schema schema : CatalogSchemas.schemasWithTables(catalog)) {
      final Resource schemaNode = nodeWriter.resource(iris.schema(schema));
      node.addProperty(DCTerms.hasPart, schemaNode);
    }
  }
}
