/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.utility;

import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.util.List;
import schemacrawler.vocabulary.TermUsage;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import tools.jackson.databind.node.ObjectNode;
import us.fatehi.utility.UtilityMarker;

/**
 * Builds the schema vocabulary terms that the <code>about_database</code> result shows, so that
 * other callers, such as server instructions, can show the same thing. Nothing is produced when the
 * vocabulary is absent or not trusted.
 */
@UtilityMarker
public final class VocabularyTerms {

  /** Maximum number of terms shown. */
  public static final int DISPLAY_TERM_LIMIT = 40;

  /** One sentence on how to use the terms. */
  public static final String USAGE_SENTENCE =
      "These are the most used terms in object names, with the number of objects using each. "
          + "Use them in name patterns for `list` and `list_members_of_tables`.";

  /**
   * Adds the <code>terms</code> array and the <code>terms_usage</code> sentence to a result object,
   * if the vocabulary is trusted and has terms.
   *
   * @param resultNode Result object to add to
   * @param vocabulary Vocabulary, may be null
   * @return True if the terms were added
   */
  public static boolean addTerms(final ObjectNode resultNode, final Vocabulary vocabulary) {
    final List<TermUsage> terms = displayTerms(vocabulary);
    if (resultNode == null || terms.isEmpty()) {
      return false;
    }
    resultNode.set("terms", mapper.valueToTree(terms));
    resultNode.put("terms_usage", USAGE_SENTENCE);
    return true;
  }

  /**
   * The terms to show, which is empty if the vocabulary is absent or not trusted.
   *
   * @param vocabulary Vocabulary, may be null
   * @return Capped list of terms
   */
  public static List<TermUsage> displayTerms(final Vocabulary vocabulary) {
    if (vocabulary == null || !vocabulary.isTrusted()) {
      return List.of();
    }
    final List<VocabularyTerm> terms = vocabulary.terms();
    return terms.subList(0, Math.min(DISPLAY_TERM_LIMIT, terms.size())).stream()
        .map(TermUsage::new)
        .toList();
  }

  private VocabularyTerms() {
    // Utility class
  }
}
