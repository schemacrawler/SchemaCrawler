/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command.options;

import static java.util.Objects.requireNonNull;

import java.util.List;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.tools.command.CommandOptions;

/**
 * Options of the {@code rdf} command. This type has no Jena type, so that it loads on a Java 17
 * runtime.
 *
 * @param baseIri Base IRI of the Direct Mapping IRIs, absolute, without a fragment, and ending with
 *     a slash
 * @param facets Facets to write, in order and without duplicates, at least one, or null for all of
 *     them; an immutable copy is kept
 * @param databaseScope Scope of the {@code urn:dbcatalog} identifier IRIs, {@code _} if not known
 */
public record SemanticOptions(String baseIri, List<SemanticFacet> facets, String databaseScope)
    implements CommandOptions {

  public SemanticOptions {
    requireNonNull(baseIri, "No base IRI provided");
    requireNonNull(databaseScope, "No database scope provided");
    if (facets == null) {
      // No facets means all of them
      facets = List.of(SemanticFacet.values());
    } else if (facets.isEmpty()) {
      throw new IllegalArgumentException("No facets provided");
    }
    facets = SemanticFacet.distinct(facets);
  }
}
