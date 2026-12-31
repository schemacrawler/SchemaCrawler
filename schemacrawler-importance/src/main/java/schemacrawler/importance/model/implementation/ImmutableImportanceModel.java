/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.model.implementation;

import static java.util.Objects.requireNonNull;

import java.io.Serial;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsUnmodifiableGraph;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.TableCluster;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.importance.model.VertexUtility;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Table;
import schemacrawler.vocabulary.Vocabulary;

final class ImmutableImportanceModel implements ImportanceModel {

  @Serial private static final long serialVersionUID = -4207936851204417763L;

  private final Graph<DatabaseObjectVertexId, SchemaEdge> catalogGraph;
  private final List<TableCluster> tableClusters;
  private final Map<DatabaseObjectVertexId, DatabaseObject> objectsByVertexId;
  private final Set<DatabaseObjectVertexId> tableVertexIds;
  private final Map<DatabaseObjectVertexId, TableImportance> tableImportance;
  private final Vocabulary vocabulary;

  ImmutableImportanceModel(
      final Graph<DatabaseObjectVertexId, SchemaEdge> catalogGraph,
      final Set<DatabaseObjectVertexId> tableVertexIds,
      final Map<DatabaseObjectVertexId, DatabaseObject> objectsByVertexId,
      final Map<DatabaseObjectVertexId, TableImportance> tableImportance,
      final List<TableCluster> tableClusters,
      final Vocabulary vocabulary) {
    this.catalogGraph =
        new AsUnmodifiableGraph<>(requireNonNull(catalogGraph, "No catalog graph provided"));
    this.tableVertexIds = Collections.unmodifiableSet(new LinkedHashSet<>(tableVertexIds));
    this.objectsByVertexId = Map.copyOf(objectsByVertexId);
    this.tableImportance = Map.copyOf(tableImportance);
    this.tableClusters = List.copyOf(tableClusters);
    this.vocabulary = requireNonNull(vocabulary, "No vocabulary provided");
  }

  @Override
  public Graph<DatabaseObjectVertexId, SchemaEdge> getCatalogGraph() {
    return catalogGraph;
  }

  @Override
  public List<TableCluster> getTableClusters() {
    return tableClusters;
  }

  @Override
  public Set<DatabaseObjectVertexId> getTableVertexIds() {
    return tableVertexIds;
  }

  @Override
  public Vocabulary getVocabulary() {
    return vocabulary;
  }

  @Override
  public Optional<DatabaseObject> lookupByVertexId(final DatabaseObjectVertexId vertexId) {
    if (vertexId == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(objectsByVertexId.get(vertexId));
  }

  @Override
  public Optional<Table> lookupTableByVertexId(final DatabaseObjectVertexId tableVertexId) {
    return lookupByVertexId(tableVertexId).filter(Table.class::isInstance).map(Table.class::cast);
  }

  @Override
  public Optional<TableImportance> lookupTableImportance(
      final DatabaseObjectVertexId tableVertexId) {
    if (tableVertexId == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(tableImportance.get(tableVertexId));
  }

  @Override
  public Optional<TableImportance> lookupTableImportance(final Table table) {
    if (table == null) {
      return Optional.empty();
    }
    return lookupTableImportance(VertexUtility.createVertexId(table));
  }
}
