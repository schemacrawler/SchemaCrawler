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
import static org.hamcrest.Matchers.notNullValue;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;
import static schemacrawler.tools.ai.functions.DescribeTablesFunctionParameters.TableDescriptionScope.INDEXES;
import static schemacrawler.tools.ai.functions.DescribeTablesFunctionParameters.TableDescriptionScope.TERMS;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.ai.functions.DescribeTablesFunctionDefinition;
import schemacrawler.tools.ai.functions.DescribeTablesFunctionParameters;
import schemacrawler.tools.ai.functions.DescribeTablesFunctionParameters.TableDescriptionScope;
import schemacrawler.tools.ai.model.AdditionalTableDetails;
import schemacrawler.tools.ai.model.CompactCatalogBuilder;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import schemacrawler.vocabulary.CatalogVocabularyAnalyzer;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import tools.jackson.databind.JsonNode;

/**
 * Tests the terms that a table can show in <code>describe_tables</code>. The test database is too
 * small to have a trusted vocabulary, so the vocabulary is built from a hand-made catalog, in which
 * two tables have the same keys as tables in the test database.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class DescribeTablesTermsTest extends AbstractFunctionTest {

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
   * Each filler table is named for one word and has columns for that word and the next two words,
   * so every word is used by three tables, and the vocabulary is trusted. The test database tables
   * AUTHORS and BOOKS are added with the same keys, and columns for all the words, and BOOKAUTHORS
   * is left out, so it has no terms.
   */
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

  private ImportanceModel trustedModel;
  private Vocabulary vocabulary;
  private Table authorsTable;

  @BeforeAll
  public void buildTrustedModel() {
    authorsTable = findTable("AUTHORS");
    vocabulary = trustedVocabulary((SchemaReference) authorsTable.getSchema());
    trustedModel = ImportanceModelBuilder.builder(catalog).withVocabulary(vocabulary).build();
  }

  @Test
  public void scopeMapsToTermsDetail() {
    assertThat(TERMS.toAdditionalTableDetails(), is(AdditionalTableDetails.TERMS));
  }

  @Test
  public void termsAreLimitedAndInRankOrder() throws Exception {
    final List<VocabularyTerm> allTerms = vocabulary.termsOf(authorsTable.key());
    // AUTHORS uses more terms than are shown
    assertThat(allTerms.size(), greaterThan(CompactCatalogBuilder.MAX_TERMS_PER_TABLE));

    final JsonNode table = describe("AUTHORS", List.of(TERMS), trustedModel);

    final JsonNode terms = table.get("terms");
    assertThat(terms, is(notNullValue()));
    assertThat(terms.size(), is(CompactCatalogBuilder.MAX_TERMS_PER_TABLE));
    for (int i = 0; i < terms.size(); i++) {
      assertThat(terms.get(i).get("word").asString(), is(allTerms.get(i).word()));
      assertThat(terms.get(i).get("count").asInt(), is(allTerms.get(i).objectCount()));
      // The stem is not shown
      assertThat(terms.get(i).has("stem"), is(false));
    }
  }

  @Test
  public void tableWithoutTermsHasNone() throws Exception {
    final JsonNode table = describe("BOOKAUTHORS", List.of(TERMS), trustedModel);

    assertThat(table.has("terms"), is(false));
  }

  @Test
  public void termsNotRequested() throws Exception {
    assertThat(describe("AUTHORS", null, trustedModel).has("terms"), is(false));
    assertThat(describe("AUTHORS", List.of(INDEXES), trustedModel).has("terms"), is(false));
  }

  @Test
  public void termsWithAnotherScope() throws Exception {
    final JsonNode table = describe("AUTHORS", List.of(TERMS, INDEXES), trustedModel);

    assertThat(table.get("terms").size(), greaterThan(0));
    assertThat(table.get("indexes").size(), greaterThan(0));
  }

  @Test
  public void untrustedVocabularyHasNoTerms() throws Exception {
    final ImportanceModel untrustedModel = ImportanceModelBuilder.builder(catalog).build();
    assertThat(untrustedModel.getVocabulary().isTrusted(), is(false));

    assertThat(describe("AUTHORS", List.of(TERMS), untrustedModel).has("terms"), is(false));
  }

  @Test
  public void noImportanceModelHasNoTerms() throws Exception {
    assertThat(describe("AUTHORS", List.of(TERMS), null).has("terms"), is(false));
  }

  @Test
  public void termsDoNotDependOnWhichTablesAreSelected() throws Exception {
    final JsonNode selected = describe("AUTHORS", List.of(TERMS), trustedModel);
    final JsonNode fromWholeCatalog = describe(null, List.of(TERMS), trustedModel, "AUTHORS");

    assertThat(selected.get("terms").size(), greaterThan(0));
    assertThat(selected.get("terms"), is(fromWholeCatalog.get("terms")));
  }

  private JsonNode describe(
      final String tableName,
      final Collection<TableDescriptionScope> scope,
      final ImportanceModel importanceModel)
      throws Exception {
    return describe(tableName, scope, importanceModel, tableName);
  }

  /** Describes the tables matching the name, and returns the document of the named table. */
  private JsonNode describe(
      final String tableNamePattern,
      final Collection<TableDescriptionScope> scope,
      final ImportanceModel importanceModel,
      final String tableName)
      throws Exception {
    final FunctionExecutor<DescribeTablesFunctionParameters> executor =
        new DescribeTablesFunctionDefinition().newExecutor();
    executor.configure(new DescribeTablesFunctionParameters(tableNamePattern, scope));
    executor.setCatalog(catalog);
    executor.setERModel(erModel);
    executor.setImportanceModel(importanceModel);
    final JsonNode tables = ((JsonFunctionReturn) executor.call()).getResult().get("tables");
    for (final JsonNode table : tables) {
      if (table.get("full_name").asString().endsWith("." + tableName)) {
        return table;
      }
    }
    throw new AssertionError("Table <%s> not described".formatted(tableName));
  }

  private Table findTable(final String name) {
    return catalog.getTables().stream()
        .filter(table -> name.equals(table.getName()))
        .findFirst()
        .orElseThrow();
  }
}
