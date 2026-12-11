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
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseInfo;
import schemacrawler.schema.Schema;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

/**
 * Writes the header node of the database, which is both an {@code owl:Ontology} and a {@code
 * dcat:Catalog}. It has no generation timestamp.
 */
public class HeaderBuilder extends AbstractShapeBuilder {

  private final DirectMappingIris iris;

  public HeaderBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    super(model, identifiers);
    this.iris = iris;
  }

  /**
   * Adds the header node.
   *
   * @param catalog Catalog
   * @param schemas Schemas that have tables in the catalog
   * @param title Output title, may be blank
   */
  public void build(final Catalog catalog, final Collection<Schema> schemas, final String title) {
    final Resource node = resource(iris.header());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    addString(node, RDFS.label, title);
    addString(node, DCTerms.title, title);
    final DatabaseInfo databaseInfo = catalog.getDatabaseInfo();
    if (databaseInfo != null) {
      addString(node, sc(ShaclAnnotations.PRODUCT_NAME), databaseInfo.getProductName());
      addString(node, sc(ShaclAnnotations.PRODUCT_VERSION), databaseInfo.getProductVersion());
    }
    for (final Schema schema : schemas) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCAT.dataset, schemaNode);
      node.addProperty(DCTerms.hasPart, schemaNode);
    }
  }
}
