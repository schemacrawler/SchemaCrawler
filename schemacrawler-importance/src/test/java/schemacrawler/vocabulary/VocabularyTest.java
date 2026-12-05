/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.NamedObjectKey;

public class VocabularyTest {

  private static NamedObjectKey key(final String name) {
    return new NamedObjectKey("", "", name);
  }

  private static List<VocabularyTerm> words(final int count) {
    final List<VocabularyTerm> terms = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      terms.add(new VocabularyTerm("word" + i, "word" + i, 100 - i));
    }
    return terms;
  }

  @Test
  public void allTermsAreReturnedWithNoLimit() {
    final Vocabulary vocabulary = new Vocabulary(words(60), Map.of(), true);

    final List<VocabularyTerm> terms = vocabulary.terms();

    assertThat(terms, hasSize(60));
    assertThat(terms.get(0).stem(), is("word0"));
    assertThat(terms.get(59).stem(), is("word59"));
  }

  @Test
  public void concurrentUse() throws Exception {
    final Vocabulary vocabulary = new Vocabulary(words(20), Map.of(), true);
    final List<VocabularyTerm> expected = vocabulary.terms();

    final ExecutorService executor = Executors.newFixedThreadPool(8);
    try {
      final List<Future<Boolean>> results = new ArrayList<>();
      for (int thread = 0; thread < 8; thread++) {
        results.add(
            executor.submit(
                () -> {
                  for (int i = 0; i < 1000; i++) {
                    if (!vocabulary.terms().equals(expected)) {
                      return false;
                    }
                  }
                  return true;
                }));
      }
      for (final Future<Boolean> result : results) {
        assertThat(result.get(), is(true));
      }
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  public void termsOfAnObjectAreAllReturnedInGivenOrder() {
    final List<VocabularyTerm> terms = words(25);
    final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner = new HashMap<>();
    termsByOwner.put(key("unit1"), terms);
    termsByOwner.put(key("unit2"), terms.subList(3, 5));
    final Vocabulary vocabulary = new Vocabulary(terms, termsByOwner, false);

    assertThat(vocabulary.termsOf(key("unit1")), is(terms));
    assertThat(vocabulary.termsOf(key("unit2")), is(terms.subList(3, 5)));
  }

  @Test
  public void termsOfAnUnknownOrMissingObjectAreEmpty() {
    final Vocabulary vocabulary = new Vocabulary(words(3), Map.of(key("unit1"), words(3)), true);

    assertThat(vocabulary.termsOf(key("unknown")), is(empty()));
    assertThat(vocabulary.termsOf(null), is(empty()));
    assertThat(new Vocabulary(words(3), Map.of(), true).termsOf(key("unit1")), is(empty()));
  }

  @Test
  public void untrustedVocabularyStillHasAllTerms() {
    final Vocabulary vocabulary = new Vocabulary(words(60), Map.of(), false);

    assertThat(vocabulary.isTrusted(), is(false));
    assertThat(vocabulary.terms(), hasSize(60));
  }

  @Test
  public void vocabularyIsImmutable() {
    final List<VocabularyTerm> terms = new ArrayList<>();
    terms.add(new VocabularyTerm("order", "order", 5));
    terms.add(new VocabularyTerm("customer", "customer", 3));
    final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner = new HashMap<>();
    final List<VocabularyTerm> ownerTerms = new ArrayList<>(terms);
    termsByOwner.put(key("unit1"), ownerTerms);
    final Vocabulary vocabulary = new Vocabulary(terms, termsByOwner, true);

    terms.clear();
    ownerTerms.clear();
    termsByOwner.clear();

    assertThat(vocabulary.terms(), hasSize(2));
    assertThat(vocabulary.termsOf(key("unit1")), hasSize(2));
    assertThrows(UnsupportedOperationException.class, () -> vocabulary.terms().clear());
    assertThrows(
        UnsupportedOperationException.class,
        () -> vocabulary.terms().add(new VocabularyTerm("word", "word", 1)));
    assertThrows(
        UnsupportedOperationException.class, () -> vocabulary.termsOf(key("unit1")).clear());
    assertThrows(
        UnsupportedOperationException.class,
        () -> vocabulary.termsOf(key("none")).add(new VocabularyTerm("word", "word", 1)));
  }

  @Test
  public void withTrustedKeepsTheTermsAndChangesTheFlag() {
    final List<VocabularyTerm> terms = words(5);
    final Vocabulary untrusted = new Vocabulary(terms, Map.of(key("unit1"), terms), false);

    final Vocabulary trusted = untrusted.withTrusted(true);

    assertThat(trusted.isTrusted(), is(true));
    assertThat(untrusted.isTrusted(), is(false));
    assertThat(trusted.terms(), is(terms));
    assertThat(trusted.termsOf(key("unit1")), is(terms));
    assertThat(trusted.withTrusted(false).isTrusted(), is(false));
  }
}
