/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.model.implementation;

import static java.util.Objects.requireNonNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.jgrapht.Graph;
import org.jgrapht.graph.AsUndirectedGraph;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.TableCluster;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.importance.model.TableImportanceMetrics;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyBuilder;
import us.fatehi.utility.Builder;
import us.fatehi.utility.Nullable;

/** Builds the immutable dependency graph foundation from a SchemaCrawler catalog. */
public final class ImportanceModelBuilder implements Builder<ImportanceModel> {

  public static ImportanceModelBuilder builder(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    return new ImportanceModelBuilder(catalog);
  }

  private final Catalog catalog;
  private final SchemaGraphAssembly assembly;
  private Vocabulary vocabulary;
  private boolean implicitAssociationsAdded;

  private ImportanceModelBuilder(final Catalog catalog) {
    this.catalog = requireNonNull(catalog, "No catalog provided");

    final Collection<Table> tables = catalog.getTables();
    final Collection<Routine> routines = catalog.getRoutines();
    final Collection<Synonym> synonyms = catalog.getSynonyms();

    assembly = new SchemaGraphAssembly();

    // First add all vertices.
    for (final Table table : tables) {
      assembly.addNode(table);
    }
    for (final Routine routine : routines) {
      assembly.addNode(routine);
    }
    for (final Synonym synonym : synonyms) {
      assembly.addNode(synonym);
    }

    // Next add all edges
    for (final Table table : tables) {
      EdgeFactory.addTableEdges(assembly, table);
    }
    for (final Routine routine : routines) {
      EdgeFactory.addRoutineEdges(assembly, routine);
    }
    for (final Synonym synonym : synonyms) {
      EdgeFactory.addSynonymEdges(assembly, synonym);
    }
  }

  @Override
  public ImportanceModel build() {
    if (assembly.catalogGraph() == null) {
      throw new IllegalStateException(
          "Build vertices and edges before building the importance model");
    }
    final Map<DatabaseObjectVertexId, TableImportanceMetrics> topologyMetrics =
        GraphMetricsCalculator.calculate(assembly.catalogGraph());

    final TableImportanceInputs inputs = new TableImportanceInputs();
    for (final Map.Entry<DatabaseObjectVertexId, Table> entry :
        assembly.tablesByVertexId().entrySet()) {
      final DatabaseObjectVertexId vertexId = entry.getKey();
      final Table table = entry.getValue();
      inputs.putInputs(table, topologyMetrics.get(vertexId));
    }

    final Map<DatabaseObjectVertexId, Integer> importanceScores =
        ImportanceScoreCalculator.calculate(inputs);
    final Map<DatabaseObjectVertexId, TableImportance> tableImportance = new LinkedHashMap<>();
    for (final Entry<DatabaseObjectVertexId, Integer> entry : importanceScores.entrySet()) {
      tableImportance.put(entry.getKey(), inputs.tableImportance(entry.getKey(), entry.getValue()));
    }

    // Table cluster affinity is direction-independent, unlike schema dependencies
    final Graph<DatabaseObjectVertexId, SchemaEdge> tableSubgraph =
        new AsUndirectedGraph<>(assembly.tableSubgraph());
    final List<TableCluster> tableClusters =
        TableClusterDetector.detectClusters(
            tableSubgraph, assembly.tablesByVertexId(), tableImportance);

    final Vocabulary modelVocabulary =
        vocabulary != null ? vocabulary : VocabularyBuilder.builder(catalog).build();

    return new ImmutableImportanceModel(
        assembly.catalogGraph(),
        assembly.tableVertexIds(),
        assembly.objectsByVertexId(),
        tableImportance,
        tableClusters,
        modelVocabulary);
  }

  /**
   * Adds the implicit associations that the ER model inferred to the dependency graph, as
   * implicit-association edges from the referencing table to the referenced table. Without an ER
   * model, or with one that has no inferred associations, the model is the same as without them.
   *
   * @param erModel ER model, which may be null
   * @return This builder
   */
  public ImportanceModelBuilder withERModel(@Nullable final ERModel erModel) {
    if (erModel != null && !implicitAssociationsAdded) {
      for (final Table table : catalog.getTables()) {
        EdgeFactory.addImplicitAssociationEdges(assembly, table, erModel);
      }
      implicitAssociationsAdded = true;
    }
    return this;
  }

  /**
   * Supplies a prebuilt vocabulary, instead of building one from the catalog when the model is
   * built.
   *
   * @param vocabulary Vocabulary to use, which must be the vocabulary of the catalog
   * @return This builder
   */
  public ImportanceModelBuilder withVocabulary(@Nullable final Vocabulary vocabulary) {
    this.vocabulary = vocabulary;
    return this;
  }
}
