/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.ai.tools.ExceptionFunctionReturn;
import schemacrawler.tools.ai.tools.FunctionCallback;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionDefinitionRegistry;
import schemacrawler.tools.ai.tools.FunctionReturn;
import schemacrawler.tools.formatter.serialize.JavaSerializedCatalog;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.SerializedCatalogUtility;

@WithTestDatabase
public class NoConnectionFunctionsTest {

  @Test
  public void toolsRunOnSnapshotWithoutConnection(final Connection connection) throws Exception {
    final Path snapshotFile = Files.createTempFile("sc_no_connection", ".ser");
    // Snapshot files are compressed, the same way the serialize command writes them
    try (final OutputStream out = new GZIPOutputStream(Files.newOutputStream(snapshotFile))) {
      new JavaSerializedCatalog(
              getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel))
          .save(out);
    }
    final Catalog catalog = SerializedCatalogUtility.deserializeCatalog(snapshotFile);
    final ERModel erModel = SchemaCrawlerUtility.buildERModel(catalog);
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();

    for (final FunctionDefinition<?> definition :
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry().getFunctionDefinitions()) {
      final FunctionCallback<?> callback =
          new FunctionCallback<>(definition, catalog, erModel, importanceModel);
      final String name = definition.getName();
      if (definition.requiresConnection()) {
        final IllegalArgumentException exception =
            assertThrows(
                IllegalArgumentException.class,
                () -> callback.execute(mapper.createObjectNode(), null),
                name);
        assertThat(exception.getMessage(), containsString("live database connection"));
        continue;
      }
      final String arguments =
          switch (name) {
            case "diagram" -> "{\"diagram_type\":\"MERMAID\"}";
            case "list_members_of_tables" -> "{\"member_type\":\"COLUMNS\"}";
            case "table_path" ->
                "{\"source_table_name\":\".*\\\\.BOOKAUTHORS\",\"target_table_name\":\".*\\\\.AUTHORS\"}";
            default -> "{}";
          };

      final FunctionReturn result = callback.execute(mapper.readTree(arguments), null);

      assertThat(name, result, not(instanceOf(ExceptionFunctionReturn.class)));
    }
  }
}
