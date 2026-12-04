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
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schema.Catalog;
import us.fatehi.utility.string.StringFormat;

/**
 * Analyzes the names of the objects in a catalog to find its {@link Vocabulary}, with no dictionary
 * and no knowledge of any language. The filters decide which words are kept. They are independent
 * of each other: each reads the names and only removes words, so the order in which they run does
 * not matter. Ranking and trust come after them, in this order:
 *
 * <ol>
 *   <li>Credit: keep a word only if it appears inside a name with two or more segments.
 *   <li>Prefixes: drop a word that starts a large share of the names of one kind of object.
 *   <li>Generic: drop a word used in the columns of many tables that is never in a table or routine
 *       name.
 *   <li>Rank: count the distinct objects using each remaining word, and drop rare words.
 *   <li>Trust: trust the result only if enough words survive and they cover enough tables.
 * </ol>
 */
public final class CatalogVocabularyAnalyzer {

  private static final Logger LOGGER = Logger.getLogger(CatalogVocabularyAnalyzer.class.getName());

  /**
   * Analyzes the names in a catalog.
   *
   * @param catalog Catalog to read the object names from
   * @return Vocabulary, which may not be trusted
   */
  public static Vocabulary analyze(final Catalog catalog) {
    return analyze(catalog, VocabularyThresholds.DEFAULT);
  }

  public static Vocabulary analyze(final Catalog catalog, final VocabularyThresholds thresholds) {
    requireNonNull(catalog, "No catalog provided");
    requireNonNull(thresholds, "No thresholds provided");
    final Names names = CatalogNames.read(catalog);
    final CatalogVocabularyAnalyzer analyzer = new CatalogVocabularyAnalyzer(names, thresholds);
    return analyzer.vocabulary();
  }

  /**
   * The share of tables that use a surviving term. A table uses a term when the term is in its own
   * name, or in the name of anything it contains, such as a column, a constraint, an index or a
   * trigger, so a term that is only in the name of a routine does not cover any table.
   */
  static double tableCoverage(final Names names, final RankedTerms rankedTerms) {
    final int tableCount = names.tableCount();
    if (tableCount == 0) {
      return 0;
    }
    int covered = 0;
    for (final NamedItem table : names.itemsOfKind(ObjectKind.TABLE)) {
      if (rankedTerms.termsByOwner().containsKey(table.key())) {
        covered++;
      }
    }
    return (double) covered / tableCount;
  }

  private final Names names;

  private final VocabularyThresholds thresholds;

  private CatalogVocabularyAnalyzer(final Names names, final VocabularyThresholds thresholds) {
    this.names = requireNonNull(names, "No names provided");
    this.thresholds = requireNonNull(thresholds, "No thresholds provided");
  }

  private Vocabulary vocabulary() {
    final UnaryOperator<Set<String>> stemFilters =
        set ->
            new CreditFilter(names)
                .andThen(new PrefixFilter(names, thresholds))
                .andThen(new GenericWordFilter(names, thresholds))
                .apply(set);
    final Set<String> stems = stemFilters.apply(names.allStems());

    final RankedTerms rankedTerms = new TermRanker(thresholds).rank(names, stems);
    final List<VocabularyTerm> terms = rankedTerms.terms();

    final double coverage = tableCoverage(names, rankedTerms);
    final boolean trusted =
        terms.size() >= thresholds.minTermCount() && coverage >= thresholds.minTableCoverage();

    LOGGER.log(
        Level.INFO,
        new StringFormat(
            "Schema vocabulary: table coverage <%.2f>, <%d> words kept, vocabulary %s",
            coverage, terms.size(), trusted ? "trusted" : "not trusted"));

    return new Vocabulary(terms, rankedTerms.termsByOwner(), trusted);
  }
}
