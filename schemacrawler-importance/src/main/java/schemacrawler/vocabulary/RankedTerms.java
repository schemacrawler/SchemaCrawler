/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;
import schemacrawler.schema.NamedObjectKey;

/**
 * The result of ranking: the terms in rank order, and for each owner the terms that it uses, also
 * in rank order. An owner is the table or routine that contains a named object, or the object
 * itself for a top-level object.
 *
 * @param terms Terms in rank order
 * @param termsByOwner Terms used by each owner, in rank order, for owners that use at least one
 */
record RankedTerms(
    List<VocabularyTerm> terms, Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner) {

  RankedTerms {
    requireNonNull(terms, "No terms provided");
    requireNonNull(termsByOwner, "No terms by owner provided");
    terms = List.copyOf(terms);
    termsByOwner = Map.copyOf(termsByOwner);
  }
}
