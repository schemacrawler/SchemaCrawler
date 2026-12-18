/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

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
 * dcat:Catalog}. It has no generation timestamp.
 */
class CatalogBuilder extends AbstractShapeBuilder implements ResourceBuilder {

  private final Catalog catalog;
  private final String title;

  /**
   * Creates a builder.
   *
   * @param context Shared model, IRIs and identifiers
   * @param catalog Catalog, whose schemas that have tables are listed
   * @param title Output title, may be blank
   */
  CatalogBuilder(final ShapeContext context, final Catalog catalog, final String title) {
    super(context);
    this.catalog = requireNonNull(catalog, "No catalog provided");
    this.title = trimToEmpty(title);
  }

  /**
   * Adds the catalog node.
   *
   * @return Node of the catalog
   */
  @Override
  public Resource build() {
    final String catalogTitle = title;
    final Resource node = resource(iris.catalog());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    addString(node, RDFS.label, catalogTitle);
    addString(node, DCTerms.title, catalogTitle);
    addExtracted(node, catalog, CatalogAnnotation.values());
    addObjectType(node, ConceptualObjectType.catalog);
    for (final Schema schema : CatalogSchemas.schemasWithTables(catalog)) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCAT.dataset, schemaNode);
      node.addProperty(DCTerms.hasPart, schemaNode);
    }
    return node;
  }
}
