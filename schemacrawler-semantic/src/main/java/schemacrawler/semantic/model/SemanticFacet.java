/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model;

import static us.fatehi.utility.Utility.isBlank;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * A part of the semantic model that can be built and retrieved on its own. The command-line name of
 * a facet uses hyphens, as in {@code object-types}. This type holds no Jena type, so that it loads
 * on a Java 17 runtime.
 */
public enum SemanticFacet {

  /** The ontology header node of the database, which lists its schemas. */
  header,
  /** The SKOS concept scheme of the SchemaCrawler object types. */
  object_types,
  /** The SHACL shapes of the schemas, tables and their columns, keys and constraints. */
  shapes;

  /**
   * Drops the facets that are listed more than once, and keeps the order in which each was first
   * listed.
   *
   * @param facets Facets, which may repeat
   * @return Immutable list of facets, without duplicates
   */
  public static List<SemanticFacet> distinct(final Collection<SemanticFacet> facets) {
    return List.copyOf(new LinkedHashSet<>(facets));
  }

  /**
   * Lists the names of all facets, as written on the command line.
   *
   * @return Names, in the order of the facets
   */
  public static List<String> names() {
    return Arrays.stream(values()).map(SemanticFacet::cliName).toList();
  }

  /**
   * Parses one facet name, ignoring case, and accepting a hyphen or an underscore.
   *
   * @param value Facet name, such as {@code object-types}
   * @return Facet
   * @throws IllegalArgumentException If the name is blank or is not a facet; the message lists the
   *     valid names
   */
  public static SemanticFacet parse(final String value) {
    if (isBlank(value)) {
      throw new IllegalArgumentException("No facet provided; valid facets are " + validNames());
    }
    final String normalized = value.trim().replace('-', '_').toLowerCase(Locale.ROOT);
    for (final SemanticFacet facet : values()) {
      if (facet.name().equals(normalized)) {
        return facet;
      }
    }
    throw new IllegalArgumentException(
        "Unknown facet <%s>; valid facets are %s".formatted(value.trim(), validNames()));
  }

  /**
   * Parses a comma-separated list of facet names. A facet that is listed twice counts once.
   *
   * @param value List of facet names
   * @return Immutable list of facets, in the order listed
   * @throws IllegalArgumentException If the list is blank, or has an empty entry or a name that is
   *     not a facet; the message lists the valid names
   */
  public static List<SemanticFacet> parseList(final String value) {
    if (isBlank(value)) {
      throw new IllegalArgumentException("No facets provided; valid facets are " + validNames());
    }
    final List<SemanticFacet> facets = new ArrayList<>();
    for (final String name : value.split(",", -1)) {
      facets.add(parse(name));
    }
    return distinct(facets);
  }

  private static String validNames() {
    return String.join(", ", names());
  }

  /**
   * Gets the name of this facet as it is written on the command line.
   *
   * @return Name with hyphens
   */
  public String cliName() {
    return name().replace('_', '-');
  }

  /**
   * Gives the command-line name, which the command-line parser accepts as well as the enum name.
   *
   * @return Name with hyphens
   */
  @Override
  public String toString() {
    return cliName();
  }
}
