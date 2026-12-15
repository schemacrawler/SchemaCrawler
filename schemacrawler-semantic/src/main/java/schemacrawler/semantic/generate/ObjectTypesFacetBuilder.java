/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import org.apache.jena.rdf.model.Model;
import us.fatehi.utility.Builder;

/**
 * Builds the {@code object_types} facet: the SKOS concept scheme of the SchemaCrawler object types.
 * The scheme is the same for every catalog, but the resource is read for each build, since a model
 * is mutable.
 */
public final class ObjectTypesFacetBuilder implements Builder<Model> {

  /**
   * Builds the facet graph.
   *
   * @return Graph with the concept scheme
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    new ConceptSchemeBuilder().build(model);
    return model;
  }
}
