/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;

/**
 * What every contributor of one facet shares: the catalog that is described, the model they add
 * triples to, the IRIs of the objects, and the identifiers of the objects.
 *
 * @param catalog Catalog, or catalog projection, that is described
 * @param model Model to add triples to
 * @param iris Direct Mapping IRIs
 * @param shapeIris SHACL shape IRIs
 * @param identifiers SchemaCrawler identifiers
 */
record ShapeContext(
    Catalog catalog,
    Model model,
    DirectMappingIris iris,
    ShaclShapeIris shapeIris,
    IdentifierIris identifiers) {

  ShapeContext {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(model, "No model provided");
    requireNonNull(iris, "No Direct Mapping IRIs provided");
    requireNonNull(shapeIris, "No shape IRIs provided");
    requireNonNull(identifiers, "No identifier IRIs provided");
  }
}
