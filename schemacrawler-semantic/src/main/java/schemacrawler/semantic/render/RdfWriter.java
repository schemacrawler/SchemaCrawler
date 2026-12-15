/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.render;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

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
public class RdfWriter {

  private final SemanticOptions options;
  private final String title;

  public RdfWriter(final SemanticOptions options, final String title) {
    this.options = requireNonNull(options, "No options provided");
    this.title = trimToEmpty(title);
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
            .withTitle(title)
            .withFacets(options.facets())
            .build();
    final Model model = semanticModel.getGraph();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    new RdfRenderer().render(model, format, catalog.getCrawlInfo(), out);
    return out.toByteArray();
  }
}
