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
 * dcat:Catalog}, then calls a {@link SchemaContributor} for each of its schemas that has tables. It
 * is the first level of the catalog, schema and table contributors, and has no generation
 * timestamp.
 */
final class CatalogContributor extends AbstractShapeContributor implements ResourceContributor {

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

    final List<Schema> schemas = schemasWithTables();
    for (final Schema schema : schemas) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCTerms.hasPart, schemaNode);
    }

    for (final Schema schema : schemas) {
      new SchemaContributor(context, schema).contribute();
    }
  }

  /**
   * Lists the schemas that have tables in the catalog. A schema that has no table in the catalog,
   * such as one that a projection emptied, is left out.
   *
   * @return Schemas that have tables, in the order of the catalog
   */
  private List<Schema> schemasWithTables() {
    return catalog.getSchemas().stream().filter(catalog::hasTables).toList();
  }
}
