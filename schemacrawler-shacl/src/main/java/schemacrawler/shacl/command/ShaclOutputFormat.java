/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command;

import static us.fatehi.utility.Utility.isBlank;

import java.util.Arrays;
import java.util.List;
import schemacrawler.tools.options.OutputFormat;
import schemacrawler.tools.options.OutputFormatState;

/**
 * Output formats of the {@code shacl} command, one for each RDF language. Common file extensions
 * such as {@code ttl} and {@code nt} are accepted as aliases of the format names. This type holds
 * the name of the Jena format as a string and no Jena type, so that it loads on a Java 17 runtime.
 */
public enum ShaclOutputFormat implements OutputFormat {
  turtle("Turtle (default)", "TURTLE_PRETTY", "ttl"),
  ntriples("N-Triples", "NTRIPLES_UTF8", "nt"),
  rdfxml("RDF/XML", "RDFXML_PRETTY", "rdf", "xml"),
  jsonld("JSON-LD", "JSONLD_PRETTY"),
  rdfjson("RDF/JSON", "RDFJSON", "rj"),
  trig("TriG, with the shapes in the default graph", "TRIG_PRETTY"),
  nquads("N-Quads, with the shapes in the default graph", "NQUADS_UTF8", "nq");

  /**
   * Lists the aliases of all formats, as {@code alias=format}.
   *
   * @return Aliases
   */
  public static List<String> aliases() {
    return Arrays.stream(values())
        .flatMap(
            format ->
                format.getFormats().stream().skip(1).map(alias -> alias + "=" + format.name()))
        .toList();
  }

  /**
   * Resolves an output format by name or alias. A blank format and the legacy {@code text} format
   * give Turtle, and matching ignores case.
   *
   * @param format Output format value
   * @return Output format, Turtle for an unsupported value
   */
  public static ShaclOutputFormat fromFormat(final String format) {
    final ShaclOutputFormat shaclFormat = fromFormatOrNull(format);
    if (shaclFormat != null) {
      return shaclFormat;
    }
    return turtle;
  }

  /**
   * Resolves an output format by name or alias.
   *
   * @param format Output format value
   * @return Output format, or null for a nonblank value that is not supported
   */
  public static ShaclOutputFormat fromFormatOrNull(final String format) {
    if (isBlank(format) || "text".equalsIgnoreCase(format.trim())) {
      return turtle;
    }
    for (final ShaclOutputFormat outputFormat : values()) {
      if (outputFormat.outputFormatState.isSupportedFormat(format.trim())) {
        return outputFormat;
      }
    }
    return null;
  }

  public static boolean isSupportedFormat(final String format) {
    return fromFormatOrNull(format) != null;
  }

  public static List<String> supportedFormats() {
    return Arrays.stream(values()).map(ShaclOutputFormat::name).toList();
  }

  private final OutputFormatState outputFormatState;
  private final String jenaFormatName;

  ShaclOutputFormat(
      final String description, final String jenaFormatName, final String... aliases) {
    outputFormatState = new OutputFormatState(name(), description, aliases);
    this.jenaFormatName = jenaFormatName;
  }

  @Override
  public String getDescription() {
    return outputFormatState.getDescription();
  }

  @Override
  public String getFormat() {
    return outputFormatState.getFormat();
  }

  @Override
  public List<String> getFormats() {
    return outputFormatState.getFormats();
  }

  /**
   * Gets the name of the constant of Jena's {@code RDFFormat} that this format writes.
   *
   * @return Name of the Jena format
   */
  public String jenaFormatName() {
    return jenaFormatName;
  }

  @Override
  public String toString() {
    return outputFormatState.toString();
  }
}
