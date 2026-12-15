/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.io.InputStream;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import us.fatehi.utility.ioresource.ClasspathInputResource;

/**
 * Adds the SchemaCrawler concept scheme of object types to the model. The scheme is a Turtle
 * resource, so that its definitions can be read and edited without touching code. It is the same
 * for every catalog.
 */
class ConceptSchemeBuilder {

  private static final String RESOURCE = "/schemacrawler/semantic/concept-scheme.ttl";

  /**
   * Reads the concept scheme into the model, after all triples that are already in it.
   *
   * @param model Model to add the scheme to
   */
  void build(final Model model) {
    requireNonNull(model, "No model provided");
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
  }
}
