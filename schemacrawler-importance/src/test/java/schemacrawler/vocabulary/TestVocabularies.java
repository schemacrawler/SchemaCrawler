/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import java.util.List;
import java.util.Map;
import schemacrawler.schema.NamedObjectKey;

/**
 * Creates hand-made vocabularies for tests in other packages, since a vocabulary cannot be created
 * directly outside its package.
 */
public final class TestVocabularies {

  /** Creates a vocabulary with no terms for individual objects. */
  public static Vocabulary of(final List<VocabularyTerm> terms, final boolean trusted) {
    return new Vocabulary(terms, Map.of(), trusted);
  }

  /** Creates a vocabulary with the terms that each object uses. */
  public static Vocabulary of(
      final List<VocabularyTerm> terms,
      final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner,
      final boolean trusted) {
    return new Vocabulary(terms, termsByOwner, trusted);
  }

  private TestVocabularies() {
    // Utility class
  }
}
