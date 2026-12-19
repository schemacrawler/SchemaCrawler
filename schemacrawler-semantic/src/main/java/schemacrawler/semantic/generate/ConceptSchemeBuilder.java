/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import java.io.IOException;
import java.io.InputStream;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import us.fatehi.utility.ioresource.ClasspathInputResource;

/**
 * Builds the {@code concepts} facet: the SKOS concept scheme of the SchemaCrawler object types. The
 * scheme is a Turtle resource, so that its definitions can be read and edited without touching
 * code. It is the same for every catalog.
 */
public final class ConceptSchemeBuilder implements ModelBuilder {

  private static final String RESOURCE = "/schemacrawler/semantic/concept-scheme.ttl";

  /** Creates a builder for the {@code concepts} facet. */
  public ConceptSchemeBuilder() {}

  /**
   * Builds the concept scheme model.
   *
   * @return Model with the concept scheme
   */
  @Override
  public Model build() {
    final Model model = FacetModels.newModel();
    try (final InputStream in = new ClasspathInputResource(RESOURCE).openNewInputStream()) {
      if (in == null) {
        throw new ExecutionRuntimeException(
            "Cannot find the concept scheme <%s>".formatted(RESOURCE));
      }
      RDFDataMgr.read(model, in, Lang.TURTLE);
    } catch (final IOException e) {
      throw new ExecutionRuntimeException(
          "Cannot read the concept scheme <%s>".formatted(RESOURCE), e);
    }
    return model;
  }
}
