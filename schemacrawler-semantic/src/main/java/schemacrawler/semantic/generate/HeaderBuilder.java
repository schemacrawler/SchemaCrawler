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

import java.util.Collection;
import org.apache.jena.rdf.model.Model;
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

/**
 * Writes the header node of the database, which is both an {@code owl:Ontology} and a {@code
 * dcat:Catalog}. It has no generation timestamp.
 */
class HeaderBuilder extends AbstractShapeBuilder {

  HeaderBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    super(model, iris, identifiers);
  }

  /**
   * Adds the header node.
   *
   * @param catalog Catalog
   * @param schemas Schemas that have tables in the catalog
   * @param title Output title, may be blank
   */
  void build(final Catalog catalog, final Collection<Schema> schemas, final String title) {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(schemas, "No schemas provided");
    final String headerTitle = trimToEmpty(title);
    final Resource node = resource(iris.header());
    node.addProperty(RDF.type, OWL2.Ontology);
    node.addProperty(RDF.type, DCAT.Catalog);
    addString(node, RDFS.label, headerTitle);
    addString(node, DCTerms.title, headerTitle);
    addExtracted(node, catalog, HeaderAnnotation.values());
    addObjectType(node, ConceptualObjectType.catalog);
    for (final Schema schema : schemas) {
      final Resource schemaNode = resource(iris.schema(schema));
      node.addProperty(DCAT.dataset, schemaNode);
      node.addProperty(DCTerms.hasPart, schemaNode);
    }
  }
}
