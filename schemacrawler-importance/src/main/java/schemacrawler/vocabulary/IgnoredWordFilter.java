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
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import us.fatehi.utility.database.IgnoreClassWords;
import us.fatehi.utility.database.IgnoreSystemWords;

/**
 * Drops an ignored word: a word that a predicate says carries no meaning for the schema, such as
 * {@code null} from a {@code not_null} constraint name, {@code rowguid} from the name of an index
 * on a column that the database engine adds, or a class word such as {@code number}. The words are
 * defined by the predicate, which is given the stem of each word. By default, the words are system
 * words and class words. The filter does not depend on where a word was found, or on any other name
 * in the catalog.
 */
final class IgnoredWordFilter implements UnaryOperator<Set<String>> {

  private final Predicate<String> ignoredWords;

  /** Ignores system words and class words. */
  IgnoredWordFilter() {
    this(new IgnoreSystemWords().or(new IgnoreClassWords()));
  }

  IgnoredWordFilter(final Predicate<String> ignoredWords) {
    this.ignoredWords = requireNonNull(ignoredWords, "No ignored words provided");
  }

  @Override
  public Set<String> apply(final Set<String> stems) {
    requireNonNull(stems, "No stems provided");
    final Set<String> kept = new HashSet<>(stems);
    kept.removeIf(ignoredWords);
    return Set.copyOf(kept);
  }
}
