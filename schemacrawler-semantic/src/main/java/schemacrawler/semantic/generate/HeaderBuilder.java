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
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.HeaderAnnotation;
import us.fatehi.utility.Builder;

/**
 * Writes the header node of the database, which is both an {@code owl:Ontology} and a {@code
 * dcat:Catalog}. It has no generation timestamp.
 */
class HeaderBuilder extends AbstractShapeBuilder implements Builder<Resource> {

  private final Catalog catalog;
  private final String title;

  /**
   * Creates a builder.
   *
   * @param context Shared model, IRIs and identifiers
   * @param catalog Catalog, whose schemas that have tables are listed
   * @param title Output title, may be blank
   */
  HeaderBuilder(final ShapeContext context, final Catalog catalog, final String title) {
    super(context);
    this.catalog = requireNonNull(catalog, "No catalog provided");
    this.title = trimToEmpty(title);
  }

  /**
   * Adds the header node.
   *
   * @return Node of the header
   */
  @Override
  public Resource build() {
    final String headerTitle = title;
    final Resource node = resource(iris.header());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    addString(node, RDFS.label, headerTitle);
    addString(node, DCTerms.title, headerTitle);
    addExtracted(node, catalog, HeaderAnnotation.values());
    addObjectType(node, ConceptualObjectType.catalog);
    for (final Schema schema : CatalogSchemas.schemasWithTables(catalog)) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCAT.dataset, schemaNode);
      node.addProperty(DCTerms.hasPart, schemaNode);
    }
    return node;
  }
}
