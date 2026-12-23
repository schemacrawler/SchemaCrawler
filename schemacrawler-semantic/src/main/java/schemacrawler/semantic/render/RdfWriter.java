/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.render;

import static java.util.Objects.requireNonNull;

import java.io.ByteArrayOutputStream;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.semantic.command.RdfOutputFormat;
import schemacrawler.semantic.command.options.SemanticOptions;
import schemacrawler.semantic.model.SemanticModel;
import schemacrawler.semantic.model.implementation.SemanticModelBuilder;

/**
 * Builds the semantic model of a catalog, and renders the union of its facets. This is the only
 * entry point from the command into the classes that load Jena, so the command loads Jena only
 * after its Java version check.
 */
public final class RdfWriter {

  private final SemanticOptions options;

  public RdfWriter(final SemanticOptions options) {
    this.options = requireNonNull(options, "No options provided");
  }

  /**
   * Builds the semantic model with the facets of the options and renders their union. Nothing is
   * returned for an invalid graph, since an exception is thrown.
   *
   * @param catalog Catalog
   * @param format Output format
   * @return UTF-8 bytes of the graph
   */
  public byte[] write(final Catalog catalog, final RdfOutputFormat format) {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(format, "No output format provided");
    final SemanticModel semanticModel =
        SemanticModelBuilder.builder(catalog)
            .withBaseIri(options.baseIri())
            .withDatabaseScope(options.databaseScope())
            .withFacets(options.facets())
            .build();
    final Model model = semanticModel.getGraph();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    new RdfRenderer().render(model, format, catalog.getCrawlInfo(), out);
    return out.toByteArray();
  }
}
