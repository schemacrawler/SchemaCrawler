/*
 * SchemaCrawler AI
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: BUSL-1.1
 */

package schemacrawler.tools.ai.function.test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.ai.functions.TableImportanceFunctionDefinition;
import schemacrawler.tools.ai.functions.TableImportanceFunctionParameters;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import tools.jackson.databind.JsonNode;

public class TableImportanceFunctionTest extends AbstractFunctionTest {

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

  /**
   * Each table is named for one word and has columns for that word and the next two words, so every
   * word is used by three tables, and the vocabulary is trusted.
   */
  private static Catalog catalogWithTrustedVocabulary() {
    final SchemaReference schema = new SchemaReference();
    final List<Table> tables = new ArrayList<>();
    for (int i = 0; i < WORDS.length; i++) {
      final LightTable table = new LightTable(schema, WORDS[i] + "_record");
      table.addColumn(WORDS[i] + "_id");
      table.addColumn(WORDS[(i + 1) % WORDS.length] + "_id");
      table.addColumn(WORDS[(i + 2) % WORDS.length] + "_id");
      tables.add(table);
    }
    return lightCatalog(tables, List.of(), List.of(), List.of());
  }

  @Test
  public void parameterDefaults() {
    assertThat(new TableImportanceFunctionParameters().maxImportantTables(), is(5));
    assertThat(new TableImportanceFunctionParameters("", null).maxImportantTables(), is(5));
  }

  @Test
  public void reportAllTablesAndViews() throws Exception {
    final JsonNode importanceWithZeroLimit =
        execute(new TableImportanceFunctionParameters("", -1)).getResult().get("importance");
    final JsonNode importanceWithNegativeLimit =
        execute(new TableImportanceFunctionParameters("", -1)).getResult().get("importance");

    assertThat(importanceWithZeroLimit.size(), greaterThan(0));
    assertThat(importanceWithNegativeLimit.size(), is(importanceWithZeroLimit.size()));
    for (int i = 1; i < importanceWithZeroLimit.size(); i++) {
      final JsonNode previous = importanceWithZeroLimit.get(i - 1);
      final JsonNode current = importanceWithZeroLimit.get(i);
      final double previousScore =
          previous.get("table_importance").get("importance_score").asDouble();
      final double currentScore =
          current.get("table_importance").get("importance_score").asDouble();
      assertThat(previousScore >= currentScore, is(true));
    }
  }

  @Test
  public void reportFilteredTablesAndViews() throws Exception {
    final JsonNode importance =
        execute(new TableImportanceFunctionParameters("PUBLIC\\.BOOKS\\.AUTHORS"))
            .getResult()
            .get("importance");

    assertThat(importance.size(), is(1));
    assertThat(importance.get(0).get("table_full_name").asString(), is("PUBLIC.BOOKS.AUTHORS"));
  }

  @Test
  public void reportDefaultMaxImportantTables() throws Exception {
    final JsonNode importance =
        execute(new TableImportanceFunctionParameters()).getResult().get("importance");

    assertThat(importance.size(), is(5));
  }

  @Test
  public void reportContainsOnlyImportanceEntries() throws Exception {
    final JsonNode result = execute(new TableImportanceFunctionParameters()).getResult();

    assertThat(result.size(), is(1));
    assertThat(result.has("importance"), is(true));
    assertThat(result.has("table_clusters"), is(false));
  }

  @Test
  public void reportHasTermsWhenVocabularyIsTrusted() throws Exception {
    final ImportanceModel importanceModel =
        ImportanceModelBuilder.builder(catalogWithTrustedVocabulary()).build();
    assertThat(importanceModel.getVocabulary().isTrusted(), is(true));

    final JsonNode importance =
        execute(new TableImportanceFunctionParameters("", -1), importanceModel)
            .getResult()
            .get("importance");

    assertThat(importance.size(), is(WORDS.length));
    for (final JsonNode entry : importance) {
      final JsonNode terms = entry.get("terms");
      assertThat(entry.get("table_full_name").asString(), terms.isArray(), is(true));
      assertThat(terms.size(), greaterThan(0));
      assertThat(terms.size(), lessThanOrEqualTo(10));
      assertThat(terms.get(0).get("word").asString().isBlank(), is(false));
      assertThat(terms.get(0).get("count").asInt(), greaterThan(0));
      assertThat(terms.get(0).has("stem"), is(false));
    }
  }

  @Test
  public void reportHasNoTermsWhenVocabularyIsNotTrusted() throws Exception {
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();
    assertThat(importanceModel.getVocabulary().isTrusted(), is(false));

    final JsonNode importance =
        execute(new TableImportanceFunctionParameters("", -1), importanceModel)
            .getResult()
            .get("importance");

    assertThat(importance.size(), greaterThan(0));
    for (final JsonNode entry : importance) {
      assertThat(entry.get("table_full_name").asString(), entry.path("terms").size(), is(0));
    }
  }

  private JsonFunctionReturn execute(final TableImportanceFunctionParameters parameters)
      throws Exception {
    return execute(parameters, ImportanceModelBuilder.builder(catalog).build());
  }

  private JsonFunctionReturn execute(
      final TableImportanceFunctionParameters parameters, final ImportanceModel importanceModel)
      throws Exception {
    final FunctionExecutor<TableImportanceFunctionParameters> executor =
        new TableImportanceFunctionDefinition().newExecutor();
    executor.configure(parameters);
    executor.setCatalog(catalog);
    executor.setERModel(erModel);
    executor.setImportanceModel(importanceModel);
    return (JsonFunctionReturn) executor.call();
  }
}
