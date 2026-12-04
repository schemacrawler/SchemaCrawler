/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.importance.model.TableImportanceMetrics;
import schemacrawler.importance.options.ImportanceOptions;
import schemacrawler.importance.options.ImportanceOptionsBuilder;
import schemacrawler.importance.report.ImportanceReport;
import schemacrawler.importance.report.ImportanceReportEntry;
import schemacrawler.importance.report.ImportanceReportGenerator;
import schemacrawler.importance.report.JsonUtility;
import schemacrawler.inclusionrule.RegularExpressionRule;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.LightImportanceModel;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.utility.TableCounts;
import schemacrawler.tools.utility.TableTraits;
import schemacrawler.utility.MetaDataUtility.SimpleDatabaseObjectType;
import schemacrawler.vocabulary.TestVocabularies;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import tools.jackson.databind.ObjectMapper;

/** Tests the vocabulary terms that the importance report shows for each table. */
class ImportanceReportTermsTest {

  private static final ObjectMapper JSON_MAPPER = JsonUtility.newJsonMapperBuilder().build();
  private static final ObjectMapper YAML_MAPPER = JsonUtility.newYamlMapperBuilder().build();

  private static ImportanceOptions allTables() {
    return ImportanceOptionsBuilder.builder()
        .withTableInclusionRule(new RegularExpressionRule(".*", ""))
        .withMaxImportantTables(-1)
        .toOptions();
  }

  private static ImportanceReportEntry entryFor(
      final ImportanceReport report, final String tableName) {
    return report.tables().stream()
        .filter(entry -> entry.tableFullName().equals(tableName))
        .findFirst()
        .orElseThrow();
  }

  private static ImportanceModel model(final Vocabulary vocabulary, final Table... tables) {
    final Map<DatabaseObjectVertexId, Table> objectsByVertexId = new HashMap<>();
    for (final Table table : tables) {
      objectsByVertexId.put(node(table), table);
    }
    return new LightImportanceModel(
        new DefaultDirectedGraph<>(SchemaEdge.class),
        objectsByVertexId.keySet(),
        objectsByVertexId,
        List.of(),
        vocabulary);
  }

  private static DatabaseObjectVertexId node(final Table table) {
    return new DatabaseObjectVertexId(table.key(), SimpleDatabaseObjectType.table);
  }

  private static Table table(final String name, final int importanceScore) {
    final Table table = new LightTable(name);
    table.setAttribute(
        TableImportance.class.getName(),
        new TableImportance(
            importanceScore,
            new TableImportanceMetrics(0, 0, 0, 0, 0),
            new TableTraits(),
            new TableCounts()));
    return table;
  }

  private static List<VocabularyTerm> terms(final int count) {
    final List<VocabularyTerm> terms = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      terms.add(new VocabularyTerm("words" + i, "word" + i, 100 - i));
    }
    return terms;
  }

  @Test
  void entryCopiesItsTermsAndRequiresThem() {
    final Table table = table("ALPHA", 5);
    final TableImportance importance =
        table.<TableImportance>getAttribute(TableImportance.class.getName());
    final List<VocabularyTerm> terms =
        new ArrayList<>(List.of(new VocabularyTerm("orders", "order", 7)));

    final ImportanceReportEntry entry =
        new ImportanceReportEntry(node(table), "ALPHA", importance, terms);
    terms.clear();

    assertThat(entry.terms(), contains(new VocabularyTerm("orders", "order", 7)));
    assertThrows(
        UnsupportedOperationException.class,
        () -> entry.terms().add(new VocabularyTerm("other", "other", 1)));
    assertThrows(
        NullPointerException.class,
        () -> new ImportanceReportEntry(node(table), "ALPHA", importance, null));
  }

  @Test
  void noTermsAreWrittenWhenTheVocabularyIsNotTrusted() {
    final Table table = table("ALPHA", 5);
    final List<VocabularyTerm> all = terms(2);
    final Vocabulary vocabulary = TestVocabularies.of(all, Map.of(table.key(), all), false);
    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, table)).report(allTables());

    final String json = JSON_MAPPER.writeValueAsString(report);

    assertThat(json, not(containsString("terms")));
  }

  @Test
  void showsAllTermsOfATableWithFewTerms() {
    final Table table = table("ALPHA", 5);
    final List<VocabularyTerm> all = terms(15);
    final Vocabulary vocabulary =
        TestVocabularies.of(
            all, Map.of(table.key(), List.of(all.get(2), all.get(4), all.get(9))), true);

    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, table)).report(allTables());

    assertThat(
        entryFor(report, "ALPHA").terms(),
        contains(
            new VocabularyTerm("words2", "word2", 98),
            new VocabularyTerm("words4", "word4", 96),
            new VocabularyTerm("words9", "word9", 91)));
  }

  @Test
  void showsNoTermsForATableThatUsesNone() {
    final Table withTerms = table("ALPHA", 5);
    final Table withoutTerms = table("BETA", 5);
    final List<VocabularyTerm> all = terms(3);
    final Vocabulary vocabulary = TestVocabularies.of(all, Map.of(withTerms.key(), all), true);

    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, withTerms, withoutTerms))
            .report(allTables());

    assertThat(entryFor(report, "ALPHA").terms(), hasSize(3));
    assertThat(entryFor(report, "BETA").terms(), is(empty()));
  }

  @Test
  void showsNoTermsWhenTheVocabularyIsNotTrusted() {
    final Table table = table("ALPHA", 5);
    final List<VocabularyTerm> all = terms(5);
    final Vocabulary vocabulary = TestVocabularies.of(all, Map.of(table.key(), all), false);

    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, table)).report(allTables());

    assertThat(entryFor(report, "ALPHA").terms(), is(empty()));
  }

  @Test
  void showsOnlyTheFirstTenTermsInGlobalRankOrder() {
    final Table table = table("ALPHA", 5);
    final List<VocabularyTerm> all = terms(15);
    final Vocabulary vocabulary = TestVocabularies.of(all, Map.of(table.key(), all), true);

    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, table)).report(allTables());

    final List<VocabularyTerm> shown = entryFor(report, "ALPHA").terms();
    assertThat(shown, hasSize(10));
    assertThat(shown.get(0), is(new VocabularyTerm("words0", "word0", 100)));
    assertThat(shown.get(9), is(new VocabularyTerm("words9", "word9", 91)));
  }

  @Test
  void termsAreWrittenInJsonAndYamlOnlyWhenTheyExist() {
    final Table withTerms = table("ALPHA", 5);
    final Table withoutTerms = table("BETA", 4);
    final List<VocabularyTerm> all = terms(2);
    final Vocabulary vocabulary = TestVocabularies.of(all, Map.of(withTerms.key(), all), true);
    final ImportanceReport report =
        new ImportanceReportGenerator(model(vocabulary, withTerms, withoutTerms))
            .report(allTables());

    final String json = JSON_MAPPER.writeValueAsString(report);
    final String yaml = YAML_MAPPER.writeValueAsString(report);

    assertThat(json, containsString("\"terms\""));
    assertThat(json, containsString("\"word\" : \"words0\""));
    assertThat(json, containsString("\"stem\" : \"word0\""));
    assertThat(json, containsString("\"object_count\" : 100"));
    assertThat(yaml, containsString("terms:"));
    // Only one of the two tables has terms
    assertThat(json.split("\"terms\"", -1).length - 1, is(1));
  }

  @Test
  void termsDoNotChangeWhichTablesAreListedOrTheirOrder() {
    final Table alpha = table("ALPHA", 5);
    final Table beta = table("BETA", 10);
    final Table gamma = table("GAMMA", 7);
    final List<VocabularyTerm> all = terms(4);
    final Vocabulary withTerms =
        TestVocabularies.of(all, Map.of(alpha.key(), all, gamma.key(), all.subList(0, 1)), true);
    final Vocabulary withoutTerms = TestVocabularies.of(List.of(), false);

    final List<String> orderWith =
        new ImportanceReportGenerator(model(withTerms, alpha, beta, gamma))
            .report(allTables()).tables().stream()
                .map(ImportanceReportEntry::tableFullName)
                .toList();
    final List<String> orderWithout =
        new ImportanceReportGenerator(model(withoutTerms, alpha, beta, gamma))
            .report(allTables()).tables().stream()
                .map(ImportanceReportEntry::tableFullName)
                .toList();

    assertThat(orderWith, contains("BETA", "GAMMA", "ALPHA"));
    assertThat(orderWith, is(orderWithout));
  }
}
