/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import java.util.HashSet;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Drops an ignored word: one from a fixed list of words that carry no meaning, such as {@code null}
 * from a {@code not_null} constraint name, and the generic words that databases put in generated
 * names, such as {@code pkey}. The filter does not depend on where a word was found, or on any
 * other name in the catalog.
 */
final class IgnoredWordFilter implements UnaryOperator<Set<String>> {

  /**
   * Words are compared as stems, in the same way as the stems of names, so that the list is written
   * as plain words. Words shorter than {@link NameTokenizer#MIN_TOKEN_LENGTH} never reach the
   * filter, and are listed here only for completeness.
   */
  private static final Set<String> IGNORED_STEMS =
      Set.of("null", "pkey", "fkey", "ibfk", "idx", "seq");

  @Override
  public Set<String> apply(final Set<String> stems) {
    requireNonNull(stems, "No stems provided");
    final Set<String> kept = new HashSet<>(stems);
    kept.removeAll(IGNORED_STEMS);
    return Set.copyOf(kept);
  }
}
