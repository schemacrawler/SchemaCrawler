/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command.options;

import static us.fatehi.utility.Utility.isBlank;

import java.net.URI;
import java.net.URISyntaxException;
import org.jspecify.annotations.Nullable;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigOptionsBuilder;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.utility.OptionsBuilder;

/** Builds {@link SemanticOptions}, and validates the base IRI before any generation starts. */
public final class SemanticOptionsBuilder
    implements OptionsBuilder<SemanticOptionsBuilder, SemanticOptions>,
        ConfigOptionsBuilder<SemanticOptionsBuilder, SemanticOptions> {

  public static final String DEFAULT_BASE_IRI = "https://example.org/db/";

  private static final String CLI_BASE_IRI = "base-iri";
  private static final String BASE_IRI = "schemacrawler.rdf." + CLI_BASE_IRI;

  /**
   * Creates a new builder, with the default option values.
   *
   * @return New builder
   */
  public static SemanticOptionsBuilder builder() {
    return new SemanticOptionsBuilder();
  }

  /**
   * Checks that a base IRI is absolute and has no fragment, and adds a trailing slash if it is
   * missing.
   *
   * @param value Base IRI, blank for the default
   * @return Valid base IRI that ends with a slash
   * @throws ConfigurationException If the base IRI is not valid
   */
  static String validateBaseIri(final String value) {
    if (isBlank(value)) {
      return DEFAULT_BASE_IRI;
    }
    final String baseIri = value.trim();
    final URI uri;
    try {
      uri = new URI(baseIri);
    } catch (final URISyntaxException e) {
      throw new ConfigurationException(
          "Invalid base IRI <%s>: %s".formatted(baseIri, e.getReason()), e);
    }
    if (!uri.isAbsolute() || uri.isOpaque()) {
      throw new ConfigurationException(
          "Invalid base IRI <%s>: it must be an absolute IRI such as https://example.org/db/"
              .formatted(baseIri));
    }
    if (uri.getRawFragment() != null) {
      throw new ConfigurationException(
          "Invalid base IRI <%s>: it must not have a fragment".formatted(baseIri));
    }
    return baseIri.endsWith("/") ? baseIri : baseIri + "/";
  }

  private String baseIri;

  private SemanticOptionsBuilder() {
    baseIri = DEFAULT_BASE_IRI;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticOptionsBuilder fromConfig(final @Nullable Config config) {
    if (config == null) {
      return this;
    }
    // The command-line option wins over its prefixed configuration-file equivalent
    final String key = config.containsKey(CLI_BASE_IRI) ? CLI_BASE_IRI : BASE_IRI;
    baseIri = validateBaseIri(config.getStringValue(key, ""));
    return this;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticOptionsBuilder fromOptions(final @Nullable SemanticOptions options) {
    if (options == null) {
      return this;
    }
    baseIri = options.baseIri();
    return this;
  }

  /** {@inheritDoc} */
  @Override
  public Config toConfig() {
    final Config config = ConfigUtility.newConfig();
    config.put(BASE_IRI, baseIri);
    return config;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticOptions toOptions() {
    return new SemanticOptions(baseIri);
  }

  /**
   * Sets the base IRI.
   *
   * @param value Base IRI, blank for the default
   * @return Builder
   * @throws ConfigurationException If the base IRI is not valid
   */
  public SemanticOptionsBuilder withBaseIri(final String value) {
    baseIri = validateBaseIri(value);
    return this;
  }
}
