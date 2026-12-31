/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.report;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import schemacrawler.filter.NamedObjectFilter;
import schemacrawler.filter.NamedObjectFilters;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.TableCluster;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.importance.options.ImportanceOptions;
import schemacrawler.inclusionrule.InclusionRule;
import schemacrawler.schema.Table;
import schemacrawler.vocabulary.TermUsage;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;

/** Builds filtered, deterministically ordered importance reports from an importance model. */
public final class ImportanceReportGenerator {

  private static final Comparator<ImportanceReportEntry> IMPORTANCE_REPORT_ENTRY_COMPARATOR =
      Comparator.comparing(ImportanceReportEntry::tableImportance)
          .thenComparing(ImportanceReportEntry::tableFullName);

  /** Maximum number of vocabulary terms shown for a table. */
  private static final int MAX_TERMS_PER_TABLE = 10;

  /** Maximum number of vocabulary terms shown for a table cluster. */
  private static final int MAX_TERMS_PER_CLUSTER = 10;

  private static <T> List<T> limit(final List<T> entries, final int maximum) {
    if (entries == null || maximum == 0) {
      return List.of();
    }
    if (maximum < 0) {
      return List.copyOf(entries);
    }
    final int limit = Math.min(entries.size(), maximum);
    return List.copyOf(entries.subList(0, limit));
  }

  /**
   * The position of each word in the vocabulary's ranked terms, or nothing if it is not trusted.
   */
  private static Map<String, Integer> termRanks(final Vocabulary vocabulary) {
    if (!vocabulary.isTrusted()) {
      return Map.of();
    }
    final Map<String, Integer> ranks = new HashMap<>();
    final List<VocabularyTerm> terms = vocabulary.terms();
    for (int i = 0; i < terms.size(); i++) {
      ranks.putIfAbsent(terms.get(i).word(), i);
    }
    return ranks;
  }

  private final ImportanceModel importanceModel;

  public ImportanceReportGenerator(final ImportanceModel importanceModel) {
    this.importanceModel = requireNonNull(importanceModel, "No importance model provided");
  }

  /** Gets the complete importance report using the supplied inclusion and limit options. */
  public ImportanceReport report(final ImportanceOptions options) {
    requireNonNull(options, "No importance options provided");
    final InclusionRule tableInclusionRule = options.getTableInclusionRule();
    final List<ImportanceReportEntry> tables =
        reportTables(tableInclusionRule, options.getMaxImportantTables());
    final List<ClusterReportEntry> tableClusters =
        limit(
            reportTableClusters(tableInclusionRule, options.getMaxClusterSize()),
            options.getMaxClusters());

    return new ImportanceReport(tableClusters, tables);
  }

  /**
   * The terms to show for a cluster: the terms used by the most members, with ties broken by global
   * rank, limited to the first terms. Every resolved member is counted, whatever the maximum
   * cluster size or the table filter. There are no terms if the vocabulary is not trusted.
   *
   * @param members All resolved members of the cluster
   * @param termRanks Position of each word in the vocabulary, which is empty if the vocabulary is
   *     not trusted
   */
  private List<TermUsage> clusterTerms(
      final List<Table> members, final Map<String, Integer> termRanks) {
    if (termRanks.isEmpty()) {
      return List.of();
    }
    final Vocabulary vocabulary = importanceModel.getVocabulary();
    final Map<String, Integer> memberCounts = new HashMap<>();
    for (final Table member : members) {
      // A term counts once for each member, however it is used
      final Set<String> memberWords = new HashSet<>();
      for (final VocabularyTerm term : vocabulary.termsOf(member.key())) {
        memberWords.add(term.word());
      }
      for (final String word : memberWords) {
        memberCounts.merge(word, 1, Integer::sum);
      }
    }
    final List<TermUsage> usages = new ArrayList<>();
    for (final Map.Entry<String, Integer> memberCount : memberCounts.entrySet()) {
      usages.add(new TermUsage(memberCount.getKey(), memberCount.getValue()));
    }
    usages.sort(
        Comparator.comparingInt(TermUsage::count)
            .reversed()
            .thenComparingInt(usage -> termRanks.getOrDefault(usage.word(), Integer.MAX_VALUE)));
    return limit(usages, MAX_TERMS_PER_CLUSTER);
  }

  private List<ClusterReportEntry> reportTableClusters(
      final InclusionRule tableInclusionRule, final int maxClusterSize) {
    final List<TableCluster> tableClusters = importanceModel.getTableClusters();
    // Quote-tolerant matching, consistent with the rest of the codebase - a regular expression
    // inclusion rule is tested against both the quoted (displayed) and unquoted full name.
    final NamedObjectFilter<Table> tableFilter = NamedObjectFilters.fullName(tableInclusionRule);

    final Vocabulary vocabulary = importanceModel.getVocabulary();
    final Map<String, Integer> termRanks = termRanks(vocabulary);

    final List<ClusterReportEntry> entries = new ArrayList<>();
    for (final TableCluster tableCluster : tableClusters) {
      final Table anchorTable =
          importanceModel.lookupTableByVertexId(tableCluster.anchorVertexId()).orElse(null);
      final String anchorFullName =
          anchorTable != null
              ? anchorTable.getFullName()
              : tableCluster.anchorVertexId().key().toString();

      boolean matchesInclusionRule = false;
      // Members that cannot be resolved to a table have no full name available, and
      // are dropped from the cluster rather than falling back to a synthetic name.
      final List<DatabaseObjectVertexId> resolvedMembers = new ArrayList<>();
      final List<String> resolvedFullNames = new ArrayList<>();
      final List<Table> resolvedTables = new ArrayList<>();

      for (final DatabaseObjectVertexId memberId : tableCluster.memberVertexIds()) {
        final Table memberTable = importanceModel.lookupTableByVertexId(memberId).orElse(null);
        if (memberTable == null) {
          continue;
        }
        resolvedMembers.add(memberId);
        resolvedFullNames.add(memberTable.getFullName());
        resolvedTables.add(memberTable);
        if (tableFilter.test(memberTable)) {
          matchesInclusionRule = true;
        }
      }

      if (!matchesInclusionRule) {
        continue;
      }

      final int totalSize = resolvedMembers.size();
      final List<DatabaseObjectVertexId> truncatedMembers;
      final List<String> truncatedFullNames;

      if (maxClusterSize > 0 && totalSize > maxClusterSize) {
        truncatedMembers = resolvedMembers.subList(0, maxClusterSize);
        truncatedFullNames = resolvedFullNames.subList(0, maxClusterSize);
      } else {
        truncatedMembers = resolvedMembers;
        truncatedFullNames = resolvedFullNames;
      }

      entries.add(
          new ClusterReportEntry(
              tableCluster.id(),
              tableCluster.anchorVertexId(),
              anchorFullName,
              totalSize,
              truncatedMembers,
              truncatedFullNames,
              clusterTerms(resolvedTables, termRanks)));
    }
    return List.copyOf(entries);
  }

  private List<ImportanceReportEntry> reportTables(
      final InclusionRule tableInclusionRule, final int maxTables) {
    final NamedObjectFilter<Table> tableFilter = NamedObjectFilters.fullName(tableInclusionRule);
    final List<ImportanceReportEntry> entries = new ArrayList<>();
    for (final DatabaseObjectVertexId vertexId : importanceModel.getTableVertexIds()) {
      final Table table = importanceModel.lookupTableByVertexId(vertexId).orElse(null);
      if (table == null || !tableFilter.test(table)) {
        continue;
      }

      final TableImportance importance =
          importanceModel.lookupTableImportance(vertexId).orElse(null);
      if (importance != null) {
        entries.add(
            new ImportanceReportEntry(
                vertexId, table.getFullName(), importance, tableTerms(table)));
      }
    }
    entries.sort(IMPORTANCE_REPORT_ENTRY_COMPARATOR);

    // Limit number of tables returned
    return limit(entries, maxTables);
  }

  /**
   * The terms to show for a table: the first terms the table uses, in global rank order, or none if
   * the vocabulary is not trusted.
   */
  private List<TermUsage> tableTerms(final Table table) {
    final Vocabulary vocabulary = importanceModel.getVocabulary();
    if (!vocabulary.isTrusted()) {
      return List.of();
    }
    return limit(vocabulary.termsOf(table.key()), MAX_TERMS_PER_TABLE).stream()
        .map(TermUsage::new)
        .toList();
  }
}
