/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.utility.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.ArrayList;
import java.util.List;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyBuilder;

/**
 * Creates vocabularies for tests by analyzing small hand-made catalogs, since a vocabulary cannot
 * be created directly outside its package. The terms and their counts come from the analysis, so
 * tests compare against the vocabulary instead of fixed values.
 */
public final class TestVocabularies {

  private static final String[] WORDS = {
    "account",
    "address",
    "agent",
    "asset",
    "balance",
    "basket",
    "branch",
    "budget",
    "campaign",
    "carrier",
    "catalog",
    "category",
    "channel",
    "claim",
    "client",
    "company",
    "contract",
    "coupon",
    "currency",
    "customer",
    "delivery",
    "department",
    "device",
    "discount",
    "document",
    "employee",
    "event",
    "factory",
    "feature",
    "forecast",
    "gateway",
    "holiday",
    "insurance",
    "inventory",
    "invoice",
    "journal",
    "ledger",
    "license",
    "manager",
    "market",
    "material",
    "member",
    "message",
    "order",
    "payment",
    "product",
    "project",
    "region",
    "review",
    "shipment",
    "supplier",
    "ticket",
    "vendor",
    "warehouse"
  };

  /** The most words that can be used to build a vocabulary. */
  public static final int MAXIMUM_WORD_COUNT = WORDS.length;

  /**
   * Creates a trusted vocabulary, with a term for each word, plus possibly the common suffix of the
   * table names.
   *
   * @param wordCount Number of words, at least 10 and at most {@link #MAXIMUM_WORD_COUNT}
   * @return Trusted vocabulary
   */
  public static Vocabulary trusted(final int wordCount) {
    final Vocabulary vocabulary = VocabularyBuilder.builder(catalog(wordCount, null, null)).build();
    assertThat("Vocabulary should be trusted", vocabulary.isTrusted(), is(true));
    assertThat(vocabulary.terms().size(), greaterThanOrEqualTo(wordCount));
    return vocabulary;
  }

  /**
   * Creates a trusted vocabulary, in which a table with the given key uses all the words, so that
   * the vocabulary has terms for that table.
   *
   * @param schema Schema of the table
   * @param tableName Name of the table
   * @return Trusted vocabulary with terms for the table
   */
  public static Vocabulary trustedWithTable(final SchemaReference schema, final String tableName) {
    final Vocabulary vocabulary = VocabularyBuilder.builder(catalog(12, schema, tableName)).build();
    assertThat("Vocabulary should be trusted", vocabulary.isTrusted(), is(true));
    return vocabulary;
  }

  /**
   * Creates a vocabulary that has terms, but is not trusted because it has too few of them.
   *
   * @return Untrusted vocabulary with terms
   */
  public static Vocabulary untrusted() {
    final Vocabulary vocabulary = VocabularyBuilder.builder(catalog(4, null, null)).build();
    assertThat("Vocabulary should not be trusted", vocabulary.isTrusted(), is(false));
    assertThat(vocabulary.terms().size(), greaterThanOrEqualTo(4));
    return vocabulary;
  }

  /**
   * Creates a vocabulary that is not trusted because it has too few terms, in which a table with
   * the given key uses all the words, so that the vocabulary still has terms for that table.
   *
   * @param schema Schema of the table
   * @param tableName Name of the table
   * @return Untrusted vocabulary with terms for the table
   */
  public static Vocabulary untrustedWithTable(
      final SchemaReference schema, final String tableName) {
    final Vocabulary vocabulary = VocabularyBuilder.builder(catalog(4, schema, tableName)).build();
    assertThat("Vocabulary should not be trusted", vocabulary.isTrusted(), is(false));
    return vocabulary;
  }

  /**
   * Each table is named for one word and has columns for that word and the next two words, so every
   * word is used by three tables.
   */
  private static Catalog catalog(
      final int wordCount, final SchemaReference tableSchema, final String tableName) {
    final SchemaReference schema = new SchemaReference();
    final List<Table> tables = new ArrayList<>();
    for (int i = 0; i < wordCount; i++) {
      final LightTable table = new LightTable(schema, WORDS[i] + "_record");
      table.addColumn(WORDS[i] + "_id");
      table.addColumn(WORDS[(i + 1) % wordCount] + "_id");
      table.addColumn(WORDS[(i + 2) % wordCount] + "_id");
      tables.add(table);
    }
    if (tableName != null) {
      final LightTable table = new LightTable(tableSchema, tableName);
      for (int i = 0; i < wordCount; i++) {
        table.addColumn(WORDS[i] + "_id");
      }
      tables.add(table);
    }
    return lightCatalog(tables, List.of(), List.of(), List.of());
  }

  private TestVocabularies() {
    // Utility class
  }
}
