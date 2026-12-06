/*
 * SchemaCrawler AI
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: BUSL-1.1
 */

package schemacrawler.tools.ai.function.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.ai.functions.DetectClustersFunctionDefinition;
import schemacrawler.tools.ai.functions.DetectClustersFunctionParameters;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import schemacrawler.vocabulary.CatalogVocabularyAnalyzer;
import schemacrawler.vocabulary.Vocabulary;
import tools.jackson.databind.JsonNode;

/**
 * Tests the terms that a cluster shows in <code>detect_clusters</code>. The test database is too
 * small to have a trusted vocabulary, so the vocabulary is built from a hand-made catalog, in which
 * two tables have the same keys as tables in the test database.
 */
public class DetectClustersTermsTest extends AbstractFunctionTest {

  private static final String[] WORDS = {
    "customer",
    "order",
    "invoice",
    "product",
    "shipment",
    "payment",
    "address",
    "supplier",
    "warehouse",
    "category",
    "contract",
    "employee"
  };

  /** Every word is used by three filler tables, so the vocabulary is trusted. */
  private static Vocabulary trustedVocabulary(final SchemaReference booksSchema) {
    final SchemaReference fillerSchema = new SchemaReference("FILLER", "FILLER");
    final List<Table> tables = new ArrayList<>();
    for (int i = 0; i < WORDS.length; i++) {
      final LightTable table = new LightTable(fillerSchema, WORDS[i] + "_record");
      table.addColumn(WORDS[i] + "_id");
      table.addColumn(WORDS[(i + 1) % WORDS.length] + "_id");
      table.addColumn(WORDS[(i + 2) % WORDS.length] + "_id");
      tables.add(table);
    }
    final LightTable authors = new LightTable(booksSchema, "AUTHORS");
    for (final String word : WORDS) {
      authors.addColumn(word + "_id");
    }
    tables.add(authors);
    final LightTable books = new LightTable(booksSchema, "BOOKS");
    books.addColumn(WORDS[0] + "_id");
    tables.add(books);

    final Vocabulary vocabulary =
        CatalogVocabularyAnalyzer.analyze(lightCatalog(tables, List.of(), List.of(), List.of()));
    assertThat("Vocabulary should be trusted", vocabulary.isTrusted(), is(true));
    return vocabulary;
  }

  @Test
  public void clustersShowTermsWhenTheVocabularyIsTrusted() throws Exception {
    final Table authors =
        catalog.getTables().stream()
            .filter(table -> table.getName().equals("AUTHORS"))
            .findFirst()
            .orElseThrow();
    final Vocabulary vocabulary = trustedVocabulary((SchemaReference) authors.getSchema());
    final ImportanceModel importanceModel =
        ImportanceModelBuilder.builder(catalog).withVocabulary(vocabulary).build();

    final JsonNode tableClusters =
        execute(new DetectClustersFunctionParameters("", -1, -1), importanceModel)
            .getResult()
            .get("table_clusters");

    boolean foundTerms = false;
    for (final JsonNode tableCluster : tableClusters) {
      if (!tableCluster.has("terms")) {
        continue;
      }
      foundTerms = true;
      final JsonNode terms = tableCluster.get("terms");
      assertThat(terms.size(), lessThanOrEqualTo(10));
      int previousCount = Integer.MAX_VALUE;
      for (final JsonNode term : terms) {
        assertThat(term.get("word").asString().isEmpty(), is(false));
        final int count = term.get("count").asInt();
        assertThat(count, greaterThan(0));
        assertThat(count, lessThanOrEqualTo(tableCluster.get("total_cluster_size").asInt()));
        assertThat(count <= previousCount, is(true));
        assertThat(term.has("stem"), is(false));
        previousCount = count;
      }
    }
    assertThat("Some cluster should show terms", foundTerms, is(true));
  }

  @Test
  public void clustersShowNoTermsWhenTheVocabularyIsNotTrusted() throws Exception {
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();
    assertThat(importanceModel.getVocabulary().isTrusted(), is(false));

    final JsonNode tableClusters =
        execute(new DetectClustersFunctionParameters("", -1, -1), importanceModel)
            .getResult()
            .get("table_clusters");

    assertThat(tableClusters.size(), greaterThan(0));
    for (final JsonNode tableCluster : tableClusters) {
      assertThat(tableCluster.has("terms"), is(false));
    }
  }

  private JsonFunctionReturn execute(
      final DetectClustersFunctionParameters parameters, final ImportanceModel importanceModel)
      throws Exception {
    final FunctionExecutor<DetectClustersFunctionParameters> executor =
        new DetectClustersFunctionDefinition().newExecutor();
    executor.configure(parameters);
    executor.setCatalog(catalog);
    executor.setERModel(erModel);
    executor.setImportanceModel(importanceModel);
    return (JsonFunctionReturn) executor.call();
  }
}
