/*
 * SchemaCrawler AI
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: BUSL-1.1
 */

package schemacrawler.tools.ai.model;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.ATTRIBUTES;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.DEFINIITION;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.INDEXES;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.REFERENCED_TABLES;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.TERMS;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.TRIGGERS;
import static schemacrawler.tools.ai.model.AdditionalTableDetails.USED_BY_OBJECTS;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.trimToEmpty;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.io.Serial;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.Table;
import schemacrawler.schema.Trigger;
import schemacrawler.tools.utility.EntityModelType;
import schemacrawler.vocabulary.TermUsage;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import tools.jackson.databind.node.ObjectNode;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonPropertyOrder({
  "full_name",
  "schema",
  "name",
  "type",
  "entity_type",
  "remarks",
  "columns",
  "primary_key",
  "referenced_tables",
  "indexes",
  "triggers",
  "used_by_objects",
  "attributes",
  "terms",
  "definition"
})
public final class TableDocument extends BaseObjectDocument {

  @Serial private static final long serialVersionUID = 1873929712139211255L;

  private final String remarks;
  private final List<ColumnDocument> columns;
  private final IndexDocument primaryKey;
  private final Collection<BaseObjectDocument> referencedTables;
  private final Collection<IndexDocument> indexes;
  private final Collection<TriggerDocument> triggers;
  private final Collection<BaseObjectDocument> usedByObjects;
  private final Map<String, String> attributes;
  private final List<TermUsage> terms;
  private final EntityModelType entityType;

  private final String definition;

  TableDocument(
      final Table table,
      final EntityModelType entityType,
      final Map<AdditionalTableDetails, Boolean> tableDetails,
      final List<TermUsage> tableTerms) {
    super(table);
    final Map<AdditionalTableDetails, Boolean> details = defaults(tableDetails);

    final Map<String, Column> referencedColumns = mapReferencedColumns(table);
    columns = new ArrayList<>();
    for (final Column column : table.getColumns()) {
      final ColumnDocument columnDocument =
          new ColumnDocument(column, referencedColumns.get(column.getName()));
      columns.add(columnDocument);
    }

    if (table.hasPrimaryKey()) {
      primaryKey = new IndexDocument(table.getPrimaryKey());
    } else {
      primaryKey = null;
    }

    if (details.get(REFERENCED_TABLES)) {
      final Collection<Table> references = table.getReferencedObjects();
      Collections.sort(new ArrayList<>(references));
      referencedTables = new ArrayList<>();
      for (final Table referencedTable : references) {
        referencedTables.add(new BaseObjectDocument(referencedTable));
      }
    } else {
      referencedTables = null;
    }

    if (details.get(INDEXES)) {
      final Collection<Index> tableIndexes = table.getIndexes();
      Collections.sort(new ArrayList<>(tableIndexes));
      indexes = new ArrayList<>();
      for (final Index index : tableIndexes) {
        indexes.add(new IndexDocument(index));
      }
    } else {
      indexes = null;
    }

    if (table.hasRemarks()) {
      final String remarks = table.getRemarks();
      this.remarks = trimToEmpty(remarks);
    } else {
      remarks = null;
    }

    if (details.get(TRIGGERS) && table.hasTriggers()) {
      final Collection<Trigger> tableTriggers = table.getTriggers();
      Collections.sort(new ArrayList<>(tableTriggers));
      triggers = new ArrayList<>();
      for (final Trigger trigger : tableTriggers) {
        triggers.add(new TriggerDocument(trigger));
      }
    } else {
      triggers = null;
    }

    if (details.get(USED_BY_OBJECTS)) {
      usedByObjects = new ArrayList<>();
      for (final DatabaseObject usingDatabaseObject : table.getUsedByObjects()) {
        usedByObjects.add(new BaseObjectDocument(usingDatabaseObject));
      }
    } else {
      usedByObjects = null;
    }

    if (details.get(DEFINIITION) && table.hasDefinition()) {
      definition = table.getDefinition();
    } else {
      definition = null;
    }

    if (details.get(ATTRIBUTES)) {
      attributes = new HashMap<>();
      table.getAttributes().entrySet().stream()
          .filter(entry -> entry.getValue() != null)
          .map(
              entry ->
                  new AbstractMap.SimpleImmutableEntry<String, String>(
                      entry.getKey(), String.valueOf(entry.getValue())))
          .filter(entry -> !"REMARKS".equals(entry.getKey()))
          .forEach(entry -> attributes.put(entry.getKey(), entry.getValue()));
    } else {
      attributes = null;
    }

    if (details.get(TERMS) && tableTerms != null && !tableTerms.isEmpty()) {
      terms = List.copyOf(tableTerms);
    } else {
      terms = null;
    }

    if (entityType == EntityModelType.unknown) {
      this.entityType = null;
    } else {
      this.entityType = entityType;
    }
  }

  public Map<String, String> getAttributes() {
    return attributes;
  }

  public List<ColumnDocument> getColumns() {
    return columns;
  }

  public String getDefinition() {
    return definition;
  }

  public EntityModelType getEntityType() {
    return entityType;
  }

  public Collection<IndexDocument> getIndexes() {
    return indexes;
  }

  public IndexDocument getPrimaryKey() {
    return primaryKey;
  }

  /**
   * For tables, these are child tables, and for views, they are "table usage".
   *
   * @return Referenced tables
   */
  public Collection<BaseObjectDocument> getReferencedTables() {
    return referencedTables;
  }

  public String getRemarks() {
    return remarks;
  }

  /**
   * The terms that the table uses, in global rank order, if they were requested and the vocabulary
   * is trusted.
   *
   * @return Terms, or null if there are none to show
   */
  public List<TermUsage> getTerms() {
    return terms;
  }

  public Collection<TriggerDocument> getTriggers() {
    return triggers;
  }

  public Collection<BaseObjectDocument> getUsedByObjects() {
    return usedByObjects;
  }

  @Override
  public ObjectNode toObjectNode() {
    return mapper.valueToTree(this);
  }

  @Override
  public String toString() {
    return toObjectNode().toString();
  }

  private Map<AdditionalTableDetails, Boolean> defaults(
      final Map<AdditionalTableDetails, Boolean> tableDetails) {
    final Map<AdditionalTableDetails, Boolean> details;
    if (tableDetails == null) {
      details = new EnumMap<>(AdditionalTableDetails.class);
    } else {
      details = tableDetails;
    }

    for (final AdditionalTableDetails additionalTableDetails : AdditionalTableDetails.values()) {
      if (!details.containsKey(additionalTableDetails)) {
        details.put(additionalTableDetails, false);
      }
    }
    return details;
  }

  private Map<String, Column> mapReferencedColumns(final Table table) {
    requireNonNull(table, "No table provided");

    final Map<String, Column> referencedColumns = new HashMap<>();
    for (final ForeignKey foreignKey : table.getImportedForeignKeys()) {
      final List<ColumnReference> columnReferences = foreignKey.getColumnReferences();
      for (final ColumnReference columnReference : columnReferences) {
        referencedColumns.put(
            columnReference.getForeignKeyColumn().getName(), columnReference.getPrimaryKeyColumn());
      }
    }
    return referencedColumns;
  }
}
