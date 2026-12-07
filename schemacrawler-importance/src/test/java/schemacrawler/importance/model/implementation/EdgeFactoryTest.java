/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.model.implementation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Synonym;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

class EdgeFactoryTest {

  @Test
  @CaptureLogs
  void addsSynonymResolutionEdgeForMockedCatalogObjects(final CapturedLogs logs) {
    final Synonym synonym = mock(Synonym.class);
    when(synonym.key()).thenReturn(new NamedObjectKey("PUBLIC", "ORDER_ALIAS"));
    final DatabaseObject orders = new LightTable(new SchemaReference(null, "PUBLIC"), "ORDERS");
    when(synonym.hasReferencedObject()).thenReturn(true);
    when(synonym.getReferencedObject()).thenReturn(null);

    final SchemaGraphAssembly assembly = new SchemaGraphAssembly();
    assembly.addNode(synonym);
    assembly.addNode(orders);

    EdgeFactory.addSynonymEdges(assembly, synonym);

    assertThat(assembly.catalogGraph().edgeSet(), hasSize(0));
    final List<String> warningMessages = logs.forLogger(EdgeFactory.class).messages(Level.WARNING);
    assertThat(warningMessages, hasSize(1));
    assertThat(warningMessages.get(0), containsString("Skipping "));
    assertThat(warningMessages.get(0), containsString(" edge with a missing endpoint"));
  }
}
