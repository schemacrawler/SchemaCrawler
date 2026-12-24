/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.model.implementation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;

import org.jgrapht.Graph;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.EdgeType;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Procedure;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightSynonym;
import schemacrawler.test.utility.crawl.LightTable;

class SchemaGraphAssemblyTest {

  @Test
  void tableSubgraphRetainsParallelTableEdgesAndExcludesNonTableEdges() {
    final Table orders = new LightTable("ORDERS");
    final Table customers = new LightTable("CUSTOMERS");
    final Procedure refreshOrders =
        new LightProcedure(new SchemaReference(null, "PUBLIC"), "REFRESH_ORDERS");

    final SchemaGraphAssembly assembly = new SchemaGraphAssembly();
    assembly.addNode(orders);
    assembly.addNode(customers);
    assembly.addNode(refreshOrders);

    final SchemaEdge foreignKey = new SchemaEdge(EdgeType.FOREIGN_KEY, null);
    final SchemaEdge impliedAssociation = new SchemaEdge(EdgeType.IMPLICIT_ASSOCIATION, null);
    final SchemaEdge routineDependency = new SchemaEdge(EdgeType.ROUTINE_DEPENDENCY, null);
    assembly.addEdge(orders, customers, foreignKey);
    assembly.addEdge(orders, customers, impliedAssociation);
    assembly.addEdge(refreshOrders, orders, routineDependency);

    final Graph<DatabaseObjectVertexId, SchemaEdge> tableSubgraph = assembly.tableSubgraph();

    assertThat(tableSubgraph.vertexSet(), hasSize(2));
    assertThat(tableSubgraph.edgeSet(), containsInAnyOrder(foreignKey, impliedAssociation));
  }

  @Test
  void edgeToObjectWithNoTypeIsNotAdded() {
    final Synonym synonym = new LightSynonym(new SchemaReference(null, "PUBLIC"), "ALIAS");

    final SchemaGraphAssembly assembly = new SchemaGraphAssembly();
    assembly.addNode(synonym);

    assertThat(
        assembly.addEdge(
            synonym, mock(DatabaseObject.class), new SchemaEdge(EdgeType.SYNONYM_RESOLUTION, null)),
        is(false));
    assertThat(assembly.catalogGraph().edgeSet(), is(empty()));
  }

  @Test
  void tableSubgraphRetainsParallelForeignKeyEdgesBetweenTheSameTables() {
    final Table orders = new LightTable("ORDERS");
    final Table customers = new LightTable("CUSTOMERS");

    final SchemaGraphAssembly assembly = new SchemaGraphAssembly();
    assembly.addNode(orders);
    assembly.addNode(customers);

    final SchemaEdge billingForeignKey =
        new SchemaEdge(EdgeType.FOREIGN_KEY, new NamedObjectKey("FK_BILLING"));
    final SchemaEdge shippingForeignKey =
        new SchemaEdge(EdgeType.FOREIGN_KEY, new NamedObjectKey("FK_SHIPPING"));
    assembly.addEdge(orders, customers, billingForeignKey);
    assembly.addEdge(orders, customers, shippingForeignKey);

    assertThat(
        assembly.tableSubgraph().edgeSet(),
        containsInAnyOrder(billingForeignKey, shippingForeignKey));
  }
}
