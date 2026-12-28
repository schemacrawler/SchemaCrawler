/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.functions;

import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.isBlank;

import java.util.ArrayList;
import java.util.Collection;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.filter.NamedObjectFilter;
import schemacrawler.filter.NamedObjectFilters;
import schemacrawler.inclusionrule.ExcludeAll;
import schemacrawler.inclusionrule.InclusionRule;
import schemacrawler.schema.Column;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.Table;
import schemacrawler.schema.Trigger;
import schemacrawler.schemacrawler.GrepOptionsBuilder;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.tools.ai.functions.ListMembersOfTablesFunctionParameters.TableMemberType;
import schemacrawler.tools.ai.model.CompactCatalogBuilder;
import schemacrawler.tools.ai.model.Document;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import schemacrawler.tools.ai.tools.base.AbstractJsonFunctionExecutor;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import us.fatehi.utility.property.PropertyName;

public final class ListMembersOfTablesFunctionExecutor
    extends AbstractJsonFunctionExecutor<ListMembersOfTablesFunctionParameters> {

  protected ListMembersOfTablesFunctionExecutor(final PropertyName functionName) {
    super(functionName);
  }

  @Override
  public JsonFunctionReturn call() throws Exception {
    final Collection<DependantObject<Table>> dependantObjects = new ArrayList<>();
    final TableMemberType memberType = commandOptions.memberType();

    for (final Table table : getSelectedCatalog().getTables()) {
      switch (memberType) {
        case COLUMNS:
          dependantObjects.addAll(table.getColumns());
          break;
        case INDEXES:
          dependantObjects.addAll(table.getIndexes());
          break;
        case FOREIGN_KEYS:
          dependantObjects.addAll(table.getForeignKeys());
          break;
        case TRIGGERS:
          dependantObjects.addAll(table.getTriggers());
          break;
        default:
          break;
      }
    }

    final String listName = memberType.name().replace('_', '-').toLowerCase();
    final ArrayNode list = createDependantObjectsArray(dependantObjects);

    return new JsonFunctionReturn(listName, list)
        .withSummary("Returned %d objects".formatted(dependantObjects.size()));
  }

  @Override
  protected SchemaCrawlerOptions createSchemaCrawlerOptions() {

    final InclusionRule grepTablesPattern = makeInclusionRule(commandOptions.tableName());

    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder()
            .includeSynonyms(new ExcludeAll())
            .includeSequences(new ExcludeAll())
            .includeRoutines(new ExcludeAll());
    final GrepOptionsBuilder grepOptionsBuilder =
        GrepOptionsBuilder.builder().includeGreppedTables(grepTablesPattern);
    return SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
        .withLimitOptions(limitOptionsBuilder.toOptions())
        .withGrepOptions(grepOptionsBuilder.toOptions());
  }

  private ArrayNode createDependantObjectsArray(
      final Collection<DependantObject<Table>> dependantObjects) {

    final ArrayNode list = mapper.createArrayNode();
    if (dependantObjects == null || dependantObjects.isEmpty()) {
      return list;
    }

    final NamedObjectFilter<DependantObject<Table>> dependantObjectFilter =
        createDependantObjectsFilter();
    for (final DependantObject<Table> dependantObject : dependantObjects) {
      if (dependantObject == null || !dependantObjectFilter.test(dependantObject)) {
        continue;
      }

      final ObjectNode objectNode = createDependentObjectNode(dependantObject);
      list.add(objectNode);
    }

    return list;
  }

  private NamedObjectFilter<DependantObject<Table>> createDependantObjectsFilter() {
    // Match each member and its owning table by full name, including quoted identifier forms
    final NamedObjectFilter<DependantObject<Table>> memberFilter =
        NamedObjectFilters.fullName(makeInclusionRule(commandOptions.memberName()));
    final NamedObjectFilter<Table> tableFilter =
        NamedObjectFilters.fullName(makeInclusionRule(commandOptions.tableName()));
    final NamedObjectFilter<DependantObject<Table>> dependantObjectFilter =
        dependantObject ->
            memberFilter.test(dependantObject) && tableFilter.test(dependantObject.getParent());
    return dependantObjectFilter;
  }

  private ObjectNode createDependentObjectNode(final DependantObject<Table> dependantObject) {

    final ERModel erModel = getSelectedERModel();
    final CompactCatalogBuilder catalogBuilder =
        CompactCatalogBuilder.builder(getSelectedCatalog(), erModel);
    final Document document;
    if (dependantObject instanceof final Column column) {
      document = catalogBuilder.buildColumnDocument(column);
    } else if (dependantObject instanceof final Index index) {
      document = catalogBuilder.buildIndexDocument(index);
    } else if (dependantObject instanceof final ForeignKey foreignKey) {
      document = catalogBuilder.buildForeignKeyDocument(foreignKey);
    } else if (dependantObject instanceof final Trigger trigger) {
      document = catalogBuilder.buildTriggerDocument(trigger);
    } else {
      document = null;
    }
    if (document == null) {
      return mapper.createObjectNode();
    }

    final ObjectNode objectNode = document.toObjectNode();
    // Add parent table
    final String schemaName = dependantObject.getSchema().getFullName();
    if (!isBlank(schemaName)) {
      objectNode.put("schema", schemaName);
    }
    objectNode.put("table", dependantObject.getParent().getName());
    return objectNode;
  }
}
