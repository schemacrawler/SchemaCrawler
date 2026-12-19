/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;

public class VocabularyBuilderTest {

  private static final VocabularyThresholds LENIENT =
      new VocabularyThresholds(3, 0.3, 10, 0.25, 1, 0);

  private static Catalog catalog() {
    return new TestCatalogBuilder()
        .table("customer", "customer_id", "customer_name")
        .table("order", "order_id", "customer_id")
        .table("invoice", "invoice_id", "order_id", "customer_id")
        .table("shipment", "shipment_id", "order_id")
        .routine("refresh_customer", "order_id")
        .sequence("invoice_number")
        .synonym("customer_alias")
        .build();
  }

  @Test
  public void usesDefaultThresholds() {
    final Catalog catalog = catalog();

    final Vocabulary actual = VocabularyBuilder.builder(catalog).build();
    final Vocabulary expected = CatalogVocabularyAnalyzer.analyze(catalog);

    assertSameVocabulary(actual, expected, catalog);
  }

  @Test
  public void usesCustomThresholds() {
    final Catalog catalog = catalog();

    final Vocabulary actual = VocabularyBuilder.builder(catalog).withThresholds(LENIENT).build();
    final Vocabulary expected = CatalogVocabularyAnalyzer.analyze(catalog, LENIENT);

    assertSameVocabulary(actual, expected, catalog);
  }

  @Test
  public void usesDefaultThresholdsForNull() {
    final Catalog catalog = catalog();
    final Vocabulary expected = CatalogVocabularyAnalyzer.analyze(catalog);

    final Vocabulary actual = VocabularyBuilder.builder(catalog).withThresholds(null).build();

    assertSameVocabulary(actual, expected, catalog);
  }

  @Test
  public void nullThresholdsReplacePreviousThresholds() {
    final Catalog catalog = catalog();
    final Vocabulary expected = CatalogVocabularyAnalyzer.analyze(catalog);

    final Vocabulary actual =
        VocabularyBuilder.builder(catalog).withThresholds(LENIENT).withThresholds(null).build();

    assertSameVocabulary(actual, expected, catalog);
  }

  @Test
  public void lastThresholdsWin() {
    final Catalog catalog = catalog();
    final Vocabulary expected = CatalogVocabularyAnalyzer.analyze(catalog, LENIENT);

    final Vocabulary actual =
        VocabularyBuilder.builder(catalog)
            .withThresholds(VocabularyThresholds.DEFAULT)
            .withThresholds(LENIENT)
            .build();

    assertSameVocabulary(actual, expected, catalog);
  }

  @Test
  public void rejectsNullCatalog() {
    assertThrows(NullPointerException.class, () -> VocabularyBuilder.builder(null));
  }

  private static void assertSameVocabulary(
      final Vocabulary actual, final Vocabulary expected, final Catalog catalog) {
    assertThat(actual.terms(), is(expected.terms()));
    assertThat(actual.isTrusted(), is(expected.isTrusted()));

    catalog
        .getTables()
        .forEach(
            table -> assertThat(actual.termsOf(table.key()), is(expected.termsOf(table.key()))));
    catalog
        .getRoutines()
        .forEach(
            routine ->
                assertThat(actual.termsOf(routine.key()), is(expected.termsOf(routine.key()))));
    catalog
        .getSequences()
        .forEach(
            sequence ->
                assertThat(actual.termsOf(sequence.key()), is(expected.termsOf(sequence.key()))));
    catalog
        .getSynonyms()
        .forEach(
            synonym ->
                assertThat(actual.termsOf(synonym.key()), is(expected.termsOf(synonym.key()))));
  }
}
