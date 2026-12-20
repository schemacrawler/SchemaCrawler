/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.junit.jupiter.api.Test;
import us.fatehi.utility.database.IgnoreClassWords;

/** Tests the filter that drops the words that a predicate ignores. */
public class IgnoredWordFilterTest {

  private static final IgnoredWordFilter FILTER = new IgnoredWordFilter();

  @Test
  public void classWordsAndAbbreviationsAreDropped() {
    assertThat(
        FILTER.apply(Set.of("number", "status", "dttm", "desc", "customer", "order")),
        containsInAnyOrder("customer", "order"));
  }

  @Test
  public void emptyInputGivesEmptyResult() {
    assertThat(FILTER.apply(Set.of()), is(empty()));
  }

  @Test
  public void noPredicateIsRejected() {
    assertThrows(NullPointerException.class, () -> new IgnoredWordFilter(null));
  }

  @Test
  public void onlyTheGivenPredicateIsUsed() {
    final IgnoredWordFilter classWordsOnly = new IgnoredWordFilter(new IgnoreClassWords());

    assertThat(classWordsOnly.apply(Set.of("null", "number")), containsInAnyOrder("null"));
  }

  @Test
  public void systemWordsAreDropped() {
    assertThat(
        FILTER.apply(Set.of("null", "pkey", "rowguid", "rowid", "customer")),
        containsInAnyOrder("customer"));
  }
}
