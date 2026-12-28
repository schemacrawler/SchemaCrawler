/*
 * SchemaCrawler AI
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: BUSL-1.1
 */

package schemacrawler.tools.ai.model;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.TERMS;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.ermodel.model.Relationship;
import schemacrawler.ermodel.model.RelationshipCardinality;
import schemacrawler.ermodel.utility.ERModelUtility;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Table;
import schemacrawler.schema.Trigger;
import schemacrawler.tools.utility.EntityModelType;
import schemacrawler.vocabulary.TermUsage;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import us.fatehi.utility.Builder;

public final class CompactCatalogBuilder implements Builder<CatalogDocument> {

  /** Maximum number of vocabulary terms shown for a table. */
  public static final int MAX_TERMS_PER_TABLE = 10;

  public static CompactCatalogBuilder builder(final Catalog catalog, final ERModel erModel) {
    return new CompactCatalogBuilder(catalog, erModel);
  }

  private final Catalog catalog;
  private final ERModel erModel;
  private final EnumMap<AdditionalTableDetails, Boolean> additionalTableDetails;
  private final EnumMap<AdditionalRoutineDetails, Boolean> additionalRoutineDetails;
  private Vocabulary vocabulary;

  private CompactCatalogBuilder(final Catalog catalog, final ERModel erModel) {
    this.catalog = requireNonNull(catalog, "No catalog provided");
    this.erModel = requireNonNull(erModel, "No ER model provided");
    additionalTableDetails = new EnumMap<>(AdditionalTableDetails.class);
    additionalRoutineDetails = new EnumMap<>(AdditionalRoutineDetails.class);
  }

  @Override
  public CatalogDocument build() {
    requireNonNull(catalog, "No catalog provided");

    final CatalogDocument catalogDocument = new CatalogDocument();
    for (final Table table : catalog.getTables()) {
      final TableDocument tableDocument = buildTableDocument(table);
      catalogDocument.addTable(tableDocument);
    }
    for (final Routine routine : catalog.getRoutines()) {
      final RoutineDocument routineDocument = buildRoutineDocument(routine);
      catalogDocument.addRoutine(routineDocument);
    }
    return catalogDocument;
  }

  public ColumnDocument buildColumnDocument(final Column column) {
    requireNonNull(column, "No column provided");
    final ColumnDocument columnDocument = new ColumnDocument(column, List.of());
    return columnDocument;
  }

  public ForeignKeyDocument buildForeignKeyDocument(final ForeignKey foreignKey) {
    requireNonNull(foreignKey, "No foreign key provided");
    // Relationship cardinality is available for entities other than bridge tables
    // For bridge tables, infer it using the utility method
    final RelationshipCardinality cardinality;
    if (erModel != null) {
      cardinality =
          erModel
              .lookupRelationship(foreignKey)
              .filter(relationship -> relationship != null)
              .map(Relationship::getType)
              .orElseGet(() -> ERModelUtility.inferCardinality(foreignKey));
    } else {
      cardinality = null;
    }
    final ForeignKeyDocument fkDocument = new ForeignKeyDocument(foreignKey, cardinality);
    return fkDocument;
  }

  public IndexDocument buildIndexDocument(final Index index) {
    requireNonNull(index, "No index provided");
    final IndexDocument indexDocument = new IndexDocument(index);
    return indexDocument;
  }

  public RoutineDocument buildRoutineDocument(final Routine routine) {
    requireNonNull(routine, "No routine provided");
    final RoutineDocument routineDocument = new RoutineDocument(routine, additionalRoutineDetails);
    return routineDocument;
  }

  public TableDocument buildTableDocument(final Table table) {
    requireNonNull(table, "No table provided");
    final EntityModelType entityType = EntityModelType.from(table);
    final TableDocument tableDocument =
        new TableDocument(table, entityType, additionalTableDetails, buildTermUsages(table));
    return tableDocument;
  }

  public TriggerDocument buildTriggerDocument(final Trigger trigger) {
    requireNonNull(trigger, "No trigger provided");
    final TriggerDocument triggerDocument = new TriggerDocument(trigger);
    return triggerDocument;
  }

  /**
   * Supplies the schema vocabulary of the catalog, so that tables can show the terms they use when
   * {@link AdditionalTableDetails#TERMS} is requested. Terms are only shown when the vocabulary is
   * trusted.
   *
   * @param vocabulary Vocabulary of the catalog, may be null
   * @return This builder
   */
  public CompactCatalogBuilder withVocabulary(final Vocabulary vocabulary) {
    this.vocabulary = vocabulary;
    return this;
  }

  public CompactCatalogBuilder withAdditionalRoutineDetails(
      final Collection<AdditionalRoutineDetails> withAdditionalRoutineDetails) {
    if (withAdditionalRoutineDetails == null || withAdditionalRoutineDetails.isEmpty()) {
      return this;
    }
    for (final AdditionalRoutineDetails additionalRoutineDetail : withAdditionalRoutineDetails) {
      additionalRoutineDetails.put(additionalRoutineDetail, true);
    }

    return this;
  }

  public CompactCatalogBuilder withAdditionalTableDetails(
      final Collection<AdditionalTableDetails> withAdditionalTableDetails) {
    if (withAdditionalTableDetails == null || withAdditionalTableDetails.isEmpty()) {
      return this;
    }
    for (final AdditionalTableDetails additionalTableDetail : withAdditionalTableDetails) {
      additionalTableDetails.put(additionalTableDetail, true);
    }
    return this;
  }

  /**
   * The terms to show for a table: the first terms it uses, in global rank order, if terms were
   * requested and the vocabulary is trusted, and none otherwise.
   */
  private List<TermUsage> buildTermUsages(final Table table) {
    final boolean termsRequested = additionalTableDetails.getOrDefault(TERMS, false);
    if (!termsRequested || vocabulary == null || !vocabulary.isTrusted()) {
      return List.of();
    }
    final List<VocabularyTerm> terms = vocabulary.termsOf(table.key());
    return terms.subList(0, Math.min(MAX_TERMS_PER_TABLE, terms.size())).stream()
        .map(TermUsage::new)
        .toList();
  }
}
