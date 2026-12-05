/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Comparator.comparingInt;
import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import schemacrawler.schema.NamedObjectKey;

/**
 * Counts the distinct top-level objects using each kept word, drops rare words, and sorts by count
 * descending and then alphabetically by stem. A word is used by a table or routine when it is in
 * the name of the table or routine, or in the name of anything it contains, such as a column or a
 * parameter. A word that is used in many columns of one table still counts once.
 *
 * <p>Each term shows one word for its stem: the alphabetically first word that differs from the
 * stem, which is usually the plural, or the stem itself when that is the only word written. The
 * shown word always occurs in a name.
 *
 * <p>The ranking also records, for each owner, the terms that it uses, so that the terms of a table
 * can be looked up. The terms of an owner are in rank order.
 *
 * <p>The result is a {@link Vocabulary} that is not trusted, because whether to trust it is decided
 * afterwards, from the ranked terms.
 */
final class TermRanker {

  private final VocabularyThresholds thresholds;

  TermRanker(final VocabularyThresholds thresholds) {
    this.thresholds = requireNonNull(thresholds, "No thresholds provided");
  }

  /**
   * Ranks the kept stems. A stem is the grouping key, and one stem can have more than one word,
   * because different written words can have the same singular form: {@code order} and {@code
   * orders} have the stem {@code order}, and {@code media} and {@code mediums} have the stem {@code
   * medium}. The count for a stem is the distinct owners that use any of its words, so an owner
   * that uses two words counts once.
   *
   * @param names Names to read the words from
   * @param stems Stems to keep, and to rank
   * @return Vocabulary of terms sorted by count descending and then by stem, without rare words,
   *     which also has the terms used by each owner. It is not trusted yet.
   */
  Vocabulary rank(final Names names, final Set<String> stems) {
    requireNonNull(names, "No names provided");
    requireNonNull(stems, "No stems provided");

    final Map<String, Set<NamedObjectKey>> ownersByStem = findOwnersByStem(names, stems);
    final Map<String, Set<String>> wordsByStem = findWordsByStem(names, stems);

    final List<VocabularyTerm> terms = rankTerms(ownersByStem, wordsByStem);
    final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner =
        groupTermsByOwner(terms, ownersByStem);

    return new Vocabulary(terms, termsByOwner, false);
  }

  /**
   * The distinct owners that use each of the given stems, in any of the names that they own. The
   * result is sorted by stem, so that ranking by count keeps ties in alphabetical order.
   */
  private Map<String, Set<NamedObjectKey>> findOwnersByStem(
      final Names names, final Set<String> stems) {
    final Map<String, Set<NamedObjectKey>> ownersByStem = new TreeMap<>();
    for (final NamedItem item : names.items()) {
      for (final Token token : item.tokenization().tokens()) {
        if (stems.contains(token.stem())) {
          ownersByStem.computeIfAbsent(token.stem(), key -> new HashSet<>()).add(item.parentKey());
        }
      }
    }
    return ownersByStem;
  }

  /**
   * The distinct words written for each of the given stems. The words are in alphabetical order, so
   * that the shown word does not depend on the order of the names.
   */
  private Map<String, Set<String>> findWordsByStem(final Names names, final Set<String> stems) {
    final Map<String, Set<String>> wordsByStem = new HashMap<>();
    for (final NamedItem item : names.items()) {
      for (final Token token : item.tokenization().tokens()) {
        if (stems.contains(token.stem())) {
          wordsByStem.computeIfAbsent(token.stem(), key -> new TreeSet<>()).add(token.word());
        }
      }
    }
    return wordsByStem;
  }

  /**
   * Lists, for each owner, the terms that it uses. The terms are added in rank order, so the terms
   * of each owner are in rank order too.
   */
  private Map<NamedObjectKey, List<VocabularyTerm>> groupTermsByOwner(
      final List<VocabularyTerm> rankedTerms, final Map<String, Set<NamedObjectKey>> ownersByStem) {
    final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner = new HashMap<>();
    for (final VocabularyTerm term : rankedTerms) {
      for (final NamedObjectKey owner : ownersByStem.get(term.stem())) {
        termsByOwner.computeIfAbsent(owner, key -> new ArrayList<>()).add(term);
      }
    }
    return termsByOwner;
  }

  /**
   * Makes a term for each stem that enough owners use, and sorts the terms by count descending.
   * Ties stay in alphabetical order of the stem, because the sort is stable and the owners are
   * sorted by stem.
   */
  private List<VocabularyTerm> rankTerms(
      final Map<String, Set<NamedObjectKey>> ownersByStem,
      final Map<String, Set<String>> wordsByStem) {
    final List<VocabularyTerm> terms = new ArrayList<>();
    for (final Map.Entry<String, Set<NamedObjectKey>> entry : ownersByStem.entrySet()) {
      final String stem = entry.getKey();
      final int objectCount = entry.getValue().size();
      if (objectCount >= thresholds.minObjectCount()) {
        final String word = shownWord(stem, wordsByStem.get(stem));
        terms.add(new VocabularyTerm(word, stem, objectCount));
      }
    }
    terms.sort(comparingInt(VocabularyTerm::objectCount).reversed());
    return terms;
  }

  /**
   * The word to show for a stem: the alphabetically first word that differs from the stem, or the
   * stem itself if it is the only word written. A stem can have several words, such as {@code
   * order} and {@code orders}, and the shown word is chosen without counting how often each is
   * used. It is a word that occurs in a name, which is not always true of the stem, as for {@code
   * categories} and its stem {@code category}.
   *
   * @param stem The singular form that groups the words
   * @param words The distinct words written for the stem, in alphabetical order
   */
  private String shownWord(final String stem, final Set<String> words) {
    for (final String word : words) {
      if (!word.equals(stem)) {
        return word;
      }
    }
    return stem;
  }
}
