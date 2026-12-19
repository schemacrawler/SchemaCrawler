/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.render;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.shacl.Shapes;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.command.RdfOutputFormat;

/**
 * Checks that a generated graph is valid SHACL, and then writes it. Nothing is written when the
 * graph is not valid.
 */
final class RdfRenderer {

  /**
   * Resolves the Jena format of an output format.
   *
   * @param format Output format
   * @return Jena format
   */
  static RDFFormat jenaFormat(final RdfOutputFormat format) {
    try {
      return (RDFFormat) RDFFormat.class.getField(format.jenaFormatName()).get(null);
    } catch (final ReflectiveOperationException e) {
      throw new ExecutionRuntimeException(
          "Jena has no format <%s> for output format <%s>"
              .formatted(format.jenaFormatName(), format.name()),
          e);
    }
  }

  /**
   * Parses the graph as SHACL, and then writes it as UTF-8, with the SchemaCrawler header as a
   * block of comment lines before it, for a format that has line comments.
   *
   * @param model Generated graph
   * @param format Output format
   * @param crawlInfo Crawl information for the header, which may be null for no header
   * @param out Stream to write to, which this method does not close
   */
  void render(
      final Model model,
      final RdfOutputFormat format,
      final CrawlInfo crawlInfo,
      final OutputStream out) {
    requireNonNull(model, "No model provided");
    requireNonNull(format, "No output format provided");
    requireNonNull(out, "No output stream provided");

    final RDFFormat jenaFormat = jenaFormat(format);
    try {
      Shapes.parse(model);
    } catch (final RuntimeException e) {
      throw new ExecutionRuntimeException(
          "The generated graph is not valid SHACL: %s".formatted(e.getMessage()), e);
    }
    try {
      final String header = header(format, crawlInfo);
      if (!header.isEmpty()) {
        out.write(header.getBytes(StandardCharsets.UTF_8));
        out.write("\n".getBytes(StandardCharsets.UTF_8));
      }
      RDFDataMgr.write(out, model, jenaFormat);
      out.flush();
    } catch (final IOException e) {
      throw new ExecutionRuntimeException("Could not write the SHACL shapes", e);
    }
  }

  /**
   * Parses the graph as SHACL, and then writes it as UTF-8.
   *
   * @param model Generated graph
   * @param format Output format
   * @param out Stream to write to, which this method does not close
   */
  void render(final Model model, final RdfOutputFormat format, final OutputStream out) {
    render(model, format, null, out);
  }

  private String header(final RdfOutputFormat format, final CrawlInfo crawlInfo) {
    if (crawlInfo == null) {
      return "";
    }
    return format.commentMarker().map(crawlInfo::toHeader).orElse("");
  }
}
