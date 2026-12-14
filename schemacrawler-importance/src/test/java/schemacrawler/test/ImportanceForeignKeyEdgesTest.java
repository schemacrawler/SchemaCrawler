/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.sql.Connection;
import java.util.List;
import org.jgrapht.Graph;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.EdgeType;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.VertexUtility;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.WithTestDatabase;

/**
 * BOOKS.CHAPTERS.BOOKID is part of two foreign keys, one to BOOKS and one to CHAPTERS itself. The
 * importance model has one foreign key edge for each foreign key.
 */
@WithTestDatabase
class ImportanceForeignKeyEdgesTest {

  @Test
  void oneForeignKeyEdgePerForeignKey(final Connection connection) {
    final Catalog catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Table chapters = table(catalog, "PUBLIC.BOOKS.CHAPTERS");
    final Table books = table(catalog, "PUBLIC.BOOKS.BOOKS");

    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();
    final Graph<DatabaseObjectVertexId, SchemaEdge> graph = importanceModel.getCatalogGraph();

    final DatabaseObjectVertexId chaptersId = VertexUtility.createVertexId(chapters);
    final DatabaseObjectVertexId booksId = VertexUtility.createVertexId(books);
    final List<DatabaseObjectVertexId> targets =
        graph.outgoingEdgesOf(chaptersId).stream()
            .filter(edge -> edge.getEdgeType() == EdgeType.FOREIGN_KEY)
            .map(graph::getEdgeTarget)
            .toList();

    assertThat(targets.size(), is(2));
    assertThat(targets, containsInAnyOrder(booksId, chaptersId));
  }

  private Table table(final Catalog catalog, final String fullName) {
    return catalog.getTables().stream()
        .filter(table -> table.getFullName().equals(fullName))
        .findFirst()
        .orElseThrow();
  }
}
