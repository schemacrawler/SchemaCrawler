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
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigOptionsBuilder;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.utility.OptionsBuilder;

/**
 * Builds {@link SemanticOptions}, and validates the base IRI and the facets before any generation
 * starts.
 */
public final class SemanticOptionsBuilder
    implements OptionsBuilder<SemanticOptionsBuilder, SemanticOptions>,
        ConfigOptionsBuilder<SemanticOptionsBuilder, SemanticOptions> {

  public static final String DEFAULT_BASE_IRI = "https://example.org/db/";

  private static final String CLI_BASE_IRI = "base-iri";
  private static final String BASE_IRI = "schemacrawler.rdf." + CLI_BASE_IRI;
  private static final String CLI_FACETS = "facets";
  private static final String FACETS = "schemacrawler.rdf." + CLI_FACETS;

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

  /**
   * Reads the facets from a configuration value. The command line gives an array of facets, since
   * it splits the value at commas; a configuration file gives a comma-separated string.
   *
   * @param value Array or collection of facets, or a list such as {@code header,object-types}
   * @return Facets, in the order listed
   * @throws ConfigurationException If the list is empty or has an unknown facet; the message lists
   *     the valid facets
   */
  static Set<SemanticFacet> validateFacets(final Object value) {
    final String list;
    if (value instanceof final Object[] array) {
      list = join(Arrays.asList(array));
    } else if (value instanceof final Collection<?> collection) {
      list = join(collection);
    } else {
      list = value == null ? "" : value.toString();
    }
    try {
      return SemanticFacet.parseList(list);
    } catch (final IllegalArgumentException e) {
      throw new ConfigurationException("Invalid facets: " + e.getMessage(), e);
    }
  }

  private static String join(final Collection<?> items) {
    return String.join(",", items.stream().map(String::valueOf).toList());
  }

  private String baseIri;
  private Set<SemanticFacet> facets;

  private SemanticOptionsBuilder() {
    baseIri = DEFAULT_BASE_IRI;
    facets = EnumSet.allOf(SemanticFacet.class);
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
    final String facetsKey = config.containsKey(CLI_FACETS) ? CLI_FACETS : FACETS;
    // A missing option keeps all facets, but an option that is present must name some
    if (config.containsKey(facetsKey)) {
      facets = validateFacets(config.getMap().get(facetsKey));
    }
    return this;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticOptionsBuilder fromOptions(final @Nullable SemanticOptions options) {
    if (options == null) {
      return this;
    }
    baseIri = options.baseIri();
    facets = new LinkedHashSet<>(options.facets());
    return this;
  }

  /** {@inheritDoc} */
  @Override
  public Config toConfig() {
    final Config config = ConfigUtility.newConfig();
    config.put(BASE_IRI, baseIri);
    config.put(FACETS, String.join(",", facets.stream().map(SemanticFacet::cliName).toList()));
    return config;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticOptions toOptions() {
    return new SemanticOptions(baseIri, facets);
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

  /**
   * Sets the facets to write.
   *
   * @param value Facets, at least one
   * @return Builder
   * @throws ConfigurationException If there are no facets
   */
  public SemanticOptionsBuilder withFacets(final Set<SemanticFacet> value) {
    if (value == null || value.isEmpty()) {
      throw new ConfigurationException(
          "Invalid facets: no facets provided; valid facets are "
              + String.join(", ", SemanticFacet.names()));
    }
    facets = new LinkedHashSet<>(value);
    return this;
  }
}
