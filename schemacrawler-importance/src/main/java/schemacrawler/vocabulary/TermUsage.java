/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.io.Serial;
import java.io.Serializable;

/**
 * A word, and how many objects use it. The meaning of the count depends on where the term is shown:
 * for the terms of a table or of the whole vocabulary it is the number of objects in the catalog
 * whose names contain the word, and for the terms of a table cluster it is the number of members of
 * the cluster that use the word.
 *
 * @param word The word shown for the term
 * @param count Number of objects that use the word
 */
public record TermUsage(String word, int count) implements Serializable {

  @Serial private static final long serialVersionUID = 6094127385120469817L;

  public TermUsage {
    word = trimToEmpty(word);
    count = Math.max(0, count);
  }

  /** Creates a term usage from a vocabulary term, using its object count. */
  public TermUsage(final VocabularyTerm term) {
    this(requireNonNull(term, "No term provided").word(), term.objectCount());
  }
}
