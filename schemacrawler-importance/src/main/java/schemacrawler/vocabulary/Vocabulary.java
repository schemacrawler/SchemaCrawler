/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import schemacrawler.schema.NamedObjectKey;

/**
 * The immutable vocabulary of a catalog: the words used in the names of its objects, ranked by the
 * number of objects that use them, the terms that each object uses, and whether the vocabulary is
 * trusted enough to show. A vocabulary is built once, and may be shared between threads. It is
 * serializable, and holds only terms, object keys and a flag, with no reference to the catalog it
 * was built from.
 *
 * <p>A vocabulary is built by {@link CatalogVocabularyAnalyzer}, and cannot be created directly.
 *
 * <p>The vocabulary provides all of its terms, whether or not it is trusted. A caller decides
 * whether to show them, using {@link #isTrusted()}, and how many to show.
 */
public final class Vocabulary implements Serializable {

  @Serial private static final long serialVersionUID = 5319084627184406213L;

  private final List<VocabularyTerm> rankedTerms;
  private final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner;
  private final boolean trusted;

  /**
   * Creates a vocabulary.
   *
   * @param rankedTerms Terms in rank order, which are copied
   * @param termsByOwner For each object, the terms it uses, in rank order, which are copied
   * @param trusted Whether the terms should be shown
   */
  Vocabulary(
      final List<VocabularyTerm> rankedTerms,
      final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner,
      final boolean trusted) {
    this.rankedTerms = List.copyOf(requireNonNull(rankedTerms, "No terms provided"));
    requireNonNull(termsByOwner, "No terms by owner provided");
    final Map<NamedObjectKey, List<VocabularyTerm>> copy = new HashMap<>();
    for (final Map.Entry<NamedObjectKey, List<VocabularyTerm>> entry : termsByOwner.entrySet()) {
      copy.put(entry.getKey(), List.copyOf(entry.getValue()));
    }
    this.termsByOwner = Map.copyOf(copy);
    this.trusted = trusted;
  }

  /** Shares the terms of another vocabulary, which are already copied and cannot be modified. */
  private Vocabulary(final Vocabulary other, final boolean trusted) {
    rankedTerms = other.rankedTerms;
    termsByOwner = other.termsByOwner;
    this.trusted = trusted;
  }

  /** Whether the vocabulary is good enough to show to a reader. */
  public boolean isTrusted() {
    return trusted;
  }

  /**
   * Returns all the terms, in rank order, whether or not the vocabulary is trusted. The returned
   * list cannot be modified.
   *
   * @return All terms, or an empty list
   */
  public List<VocabularyTerm> terms() {
    return rankedTerms;
  }

  /**
   * Returns all the terms used by an object, in rank order, whether or not the vocabulary is
   * trusted. An object uses a term when the term is in its name, or in the name of an object it
   * contains. The returned list cannot be modified.
   *
   * @param owner Key of a table or view, routine, sequence or synonym
   * @return Terms of the object, or an empty list if there are none or the object is not known
   */
  public List<VocabularyTerm> termsOf(final NamedObjectKey owner) {
    if (owner == null) {
      return List.of();
    }
    return termsByOwner.getOrDefault(owner, List.of());
  }

  public int size() {
    return rankedTerms.size();
  }

  @Override
  public String toString() {
    return String.format(
        "vocabulary (%d term(s)%s)", rankedTerms.size(), trusted ? ", trusted" : ", untrusted");
  }

  /**
   * Returns a vocabulary with the same terms, and the given trust decision. The ranker creates a
   * vocabulary whose trust is not yet decided, and the analyzer then judges it.
   *
   * @param trusted Whether the terms should be shown
   * @return Vocabulary with the same terms
   */
  Vocabulary withTrusted(final boolean trusted) {
    return new Vocabulary(this, trusted);
  }
}
