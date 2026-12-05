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
import java.util.UUID;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.TableCluster;
import schemacrawler.importance.options.ImportanceOptions;
import schemacrawler.importance.options.ImportanceOptionsBuilder;
import schemacrawler.importance.report.ClusterReportEntry;
import schemacrawler.importance.report.ImportanceReport;
import schemacrawler.importance.report.ImportanceReportGenerator;
import schemacrawler.importance.report.JsonUtility;
import schemacrawler.inclusionrule.RegularExpressionRule;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.LightImportanceModel;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.utility.MetaDataUtility.SimpleDatabaseObjectType;
import schemacrawler.vocabulary.TermUsage;
import schemacrawler.vocabulary.TestVocabularies;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import tools.jackson.databind.ObjectMapper;

/** Tests the vocabulary terms that the importance report shows for each table cluster. */
class ImportanceClusterTermsTest {

  private static final ObjectMapper JSON_MAPPER = JsonUtility.newJsonMapperBuilder().build();
  private static final ObjectMapper YAML_MAPPER = JsonUtility.newYamlMapperBuilder().build();

  private static final VocabularyTerm ORDER = term("order", 100);
  private static final VocabularyTerm CUSTOMER = term("customer", 90);
  private static final VocabularyTerm INVOICE = term("invoice", 80);
  private static final VocabularyTerm WAREHOUSE = term("warehouse", 70);

  private static DatabaseObjectVertexId node(final Table table) {
    return new DatabaseObjectVertexId(table.key(), SimpleDatabaseObjectType.table);
  }

  private static ImportanceOptions options(final String tableRegex, final int maxClusterSize) {
    return ImportanceOptionsBuilder.builder()
        .withTableInclusionRule(new RegularExpressionRule(tableRegex, ""))
        .withMaxClusterSize(maxClusterSize)
        .toOptions();
  }

  private static ClusterReportEntry report(
      final Vocabulary vocabulary,
      final ImportanceOptions options,
      final List<Table> members,
      final Map<Table, List<VocabularyTerm>> termsByTable) {
    return reportOf(vocabulary, options, members, termsByTable).clusters().get(0);
  }

  private static ImportanceReport reportOf(
      final Vocabulary vocabulary,
      final ImportanceOptions options,
      final List<Table> members,
      final Map<Table, List<VocabularyTerm>> termsByTable) {
    final Map<DatabaseObjectVertexId, Table> objectsByVertexId = new HashMap<>();
    final List<DatabaseObjectVertexId> memberIds = new ArrayList<>();
    for (final Table table : members) {
      final DatabaseObjectVertexId vertexId = node(table);
      objectsByVertexId.put(vertexId, table);
      memberIds.add(vertexId);
    }
    final TableCluster cluster = new TableCluster(UUID.randomUUID(), memberIds.get(0), memberIds);
    final ImportanceModel model =
        new LightImportanceModel(
            new DefaultDirectedGraph<>(SchemaEdge.class),
            objectsByVertexId.keySet(),
            objectsByVertexId,
            List.of(cluster),
            vocabulary);
    return new ImportanceReportGenerator(model).report(options);
  }

  private static VocabularyTerm term(final String word, final int objectCount) {
    return new VocabularyTerm(word, word, objectCount);
  }

  private static Vocabulary vocabulary(
      final boolean trusted,
      final List<VocabularyTerm> ranked,
      final Map<Table, List<VocabularyTerm>> termsByTable) {
    final Map<NamedObjectKey, List<VocabularyTerm>> byKey = new HashMap<>();
    termsByTable.forEach((table, terms) -> byKey.put(table.key(), terms));
    return TestVocabularies.of(ranked, byKey, trusted);
  }

  @Test
  void breaksTiesByVocabularyOrder() {
    final Table a = new LightTable("A");
    final Table b = new LightTable("B");
    final Map<Table, List<VocabularyTerm>> terms =
        Map.of(a, List.of(CUSTOMER, INVOICE), b, List.of(CUSTOMER, INVOICE));
    final Vocabulary vocabulary = vocabulary(true, List.of(CUSTOMER, INVOICE), terms);

    final ClusterReportEntry entry = report(vocabulary, options(".*", -1), List.of(a, b), terms);

    assertThat(entry.terms(), contains(new TermUsage("customer", 2), new TermUsage("invoice", 2)));
  }

  @Test
  void clusterEntryCopiesItsTermsAndRequiresThem() {
    final Table table = new LightTable("ALPHA");
    final DatabaseObjectVertexId vertexId = node(table);
    final List<TermUsage> terms = new ArrayList<>(List.of(new TermUsage("order", 3)));

    final ClusterReportEntry entry =
        new ClusterReportEntry(
            UUID.randomUUID(), vertexId, "ALPHA", 1, List.of(vertexId), List.of("ALPHA"), terms);
    terms.clear();

    assertThat(entry.terms(), contains(new TermUsage("order", 3)));
    assertThrows(
        UnsupportedOperationException.class, () -> entry.terms().add(new TermUsage("other", 1)));
    assertThrows(
        NullPointerException.class,
        () ->
            new ClusterReportEntry(
                UUID.randomUUID(),
                vertexId,
                "ALPHA",
                1,
                List.of(vertexId),
                List.of("ALPHA"),
                null));
  }

  @Test
  void countsAllMembersWhenOnlyOneMatchesTheTableFilter() {
    final Table a = new LightTable("A");
    final Table b = new LightTable("B");
    final Table c = new LightTable("C");
    final Map<Table, List<VocabularyTerm>> terms =
        Map.of(a, List.of(ORDER), b, List.of(ORDER), c, List.of(ORDER));
    final Vocabulary vocabulary = vocabulary(true, List.of(ORDER), terms);

    final ClusterReportEntry entry = report(vocabulary, options("C", -1), List.of(a, b, c), terms);

    assertThat(entry.terms(), contains(new TermUsage("order", 3)));
  }

  @Test
  void countsAllResolvedMembersWhenTheMemberListIsShortened() {
    final List<Table> members = new ArrayList<>();
    final Map<Table, List<VocabularyTerm>> terms = new HashMap<>();
    for (int i = 0; i < 12; i++) {
      final Table table = new LightTable("T" + i);
      members.add(table);
      terms.put(table, List.of(ORDER));
    }
    final Vocabulary vocabulary = vocabulary(true, List.of(ORDER), terms);

    final ClusterReportEntry entry = report(vocabulary, options(".*", 5), members, terms);

    assertThat(entry.memberTableFullNames(), hasSize(5));
    assertThat(entry.totalClusterSize(), is(12));
    assertThat(entry.terms(), contains(new TermUsage("order", 12)));
  }

  @Test
  void listsATermUsedByOnlyOneMember() {
    final Table a = new LightTable("A");
    final Table b = new LightTable("B");
    final Map<Table, List<VocabularyTerm>> terms =
        Map.of(a, List.of(ORDER, WAREHOUSE), b, List.of(ORDER));
    final Vocabulary vocabulary = vocabulary(true, List.of(ORDER, WAREHOUSE), terms);

    final ClusterReportEntry entry = report(vocabulary, options(".*", -1), List.of(a, b), terms);

    assertThat(entry.terms(), contains(new TermUsage("order", 2), new TermUsage("warehouse", 1)));
  }

  @Test
  void ranksTermsByTheNumberOfMembersUsingThem() {
    final Table a = new LightTable("A");
    final Table b = new LightTable("B");
    final Table c = new LightTable("C");
    final Table d = new LightTable("D");
    final Map<Table, List<VocabularyTerm>> terms =
        Map.of(
            a,
            List.of(ORDER, CUSTOMER),
            b,
            List.of(ORDER, CUSTOMER),
            c,
            List.of(ORDER),
            d,
            List.of(WAREHOUSE));
    final Vocabulary vocabulary =
        vocabulary(true, List.of(ORDER, CUSTOMER, INVOICE, WAREHOUSE), terms);

    final ClusterReportEntry entry =
        report(vocabulary, options(".*", -1), List.of(a, b, c, d), terms);

    assertThat(
        entry.terms(),
        contains(
            new TermUsage("order", 3),
            new TermUsage("customer", 2),
            new TermUsage("warehouse", 1)));
  }

  @Test
  void showsNoTermsForAClusterWhoseMembersUseNone() {
    final Table a = new LightTable("A");
    final Map<Table, List<VocabularyTerm>> terms = Map.of();
    final Vocabulary vocabulary = vocabulary(true, List.of(ORDER), terms);

    final ClusterReportEntry entry = report(vocabulary, options(".*", -1), List.of(a), terms);

    assertThat(entry.terms(), is(empty()));
  }

  @Test
  void showsNoTermsWhenTheVocabularyIsNotTrusted() {
    final Table a = new LightTable("A");
    final Map<Table, List<VocabularyTerm>> terms = Map.of(a, List.of(ORDER));
    final Vocabulary vocabulary = vocabulary(false, List.of(ORDER), terms);

    final ImportanceReport report = reportOf(vocabulary, options(".*", -1), List.of(a), terms);

    assertThat(report.clusters().get(0).terms(), is(empty()));
    assertThat(JSON_MAPPER.writeValueAsString(report), not(containsString("terms")));
  }

  @Test
  void showsOnlyTheFirstTenTerms() {
    final List<VocabularyTerm> ranked = new ArrayList<>();
    for (int i = 0; i < 25; i++) {
      ranked.add(term(String.format("word%02d", i), 100 - i));
    }
    final Table a = new LightTable("A");
    final Map<Table, List<VocabularyTerm>> terms = Map.of(a, ranked);
    final Vocabulary vocabulary = vocabulary(true, ranked, terms);

    final ClusterReportEntry entry = report(vocabulary, options(".*", -1), List.of(a), terms);

    assertThat(entry.terms(), hasSize(10));
    assertThat(entry.terms().get(0), is(new TermUsage("word00", 1)));
    assertThat(entry.terms().get(9), is(new TermUsage("word09", 1)));
  }

  @Test
  void termsAreWrittenInJsonAndYamlWhenTheyExist() {
    final Table a = new LightTable("A");
    final Map<Table, List<VocabularyTerm>> terms = Map.of(a, List.of(ORDER));
    final Vocabulary vocabulary = vocabulary(true, List.of(ORDER), terms);

    final ImportanceReport report = reportOf(vocabulary, options(".*", -1), List.of(a), terms);
    final String json = JSON_MAPPER.writeValueAsString(report);
    final String yaml = YAML_MAPPER.writeValueAsString(report);

    assertThat(json, containsString("\"terms\""));
    assertThat(json, containsString("\"word\" : \"order\""));
    assertThat(json, containsString("\"count\" : 1"));
    assertThat(yaml, containsString("terms:"));
  }
}
