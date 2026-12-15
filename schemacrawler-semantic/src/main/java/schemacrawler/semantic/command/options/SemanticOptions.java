/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command.options;

import static java.util.Objects.requireNonNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.tools.command.CommandOptions;

/**
 * Options of the {@code rdf} command. This type has no Jena type, so that it loads on a Java 17
 * runtime.
 *
 * @param baseIri Base IRI of the Direct Mapping IRIs, absolute, without a fragment, and ending with
 *     a slash
 * @param facets Facets to write, at least one, or null for all of them; an immutable copy is kept
 */
public record SemanticOptions(String baseIri, Set<SemanticFacet> facets) implements CommandOptions {

  public SemanticOptions {
    requireNonNull(baseIri, "No base IRI provided");
    if (facets == null) {
      // No facets means all of them
      facets = EnumSet.allOf(SemanticFacet.class);
    } else if (facets.isEmpty()) {
      throw new IllegalArgumentException("No facets provided");
    }
    facets = Collections.unmodifiableSet(new LinkedHashSet<>(facets));
  }
}
