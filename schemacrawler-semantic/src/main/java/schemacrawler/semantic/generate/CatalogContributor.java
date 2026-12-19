/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import java.util.List;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Schema;
import schemacrawler.semantic.annotations.CatalogAnnotation;
import schemacrawler.semantic.annotations.ConceptualObjectType;

/**
 * Writes the catalog node of the database, which is both an {@code owl:Ontology} and a {@code
 * dcat:Catalog}, then each of its schemas that has tables. It has no generation timestamp.
 */
class CatalogContributor extends AbstractShapeBuilder implements ResourceContributor {

  /**
   * Creates a contributor.
   *
   * @param context Shared model, IRIs, identifiers and catalog, whose schemas that have tables are
   *     listed
   */
  CatalogContributor(final ShapeContext context) {
    super(context);
  }

  /** Adds the catalog node. */
  @Override
  public void contribute() {
    final String title = catalog.getCrawlInfo().getTitle();
    final Resource node = resource(iris.catalog());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    addString(node, RDFS.label, title);
    addString(node, DCTerms.title, title);
    addExtracted(node, catalog, CatalogAnnotation.values());
    addObjectType(node, ConceptualObjectType.catalog);

    final List<Schema> schemas = CatalogSchemas.schemasWithTables(catalog);
    for (final Schema schema : schemas) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCTerms.hasPart, schemaNode);
    }

    for (final Schema schema : schemas) {
      new SchemaContributor(context, schema).contribute();
    }
  }
}
