/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.Files.readString;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.utility.DatabaseTestUtility.ALL_TABLE_COUNT;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import schemacrawler.schemacrawler.InfoLevel;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaInfoLevelBuilder;
import schemacrawler.test.utility.BaseAdditionalDatabaseTest;
import schemacrawler.test.utility.TestSerializeCatalogUtility;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptionsBuilder;
import schemacrawler.tools.databaseconnector.DatabaseConnectionOptions;
import schemacrawler.tools.databaseconnector.DatabaseConnector;
import schemacrawler.tools.databaseconnector.DatabaseConnectorRegistry;
import schemacrawler.tools.databaseconnector.DatabaseServerHostConnectionOptions;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.MultiUseUserCredentials;

@TestInstance(Lifecycle.PER_CLASS)
@WithTestDatabase
public class OfflineTest extends BaseAdditionalDatabaseTest {

  private Path serializedCatalogFile;

  @BeforeEach
  public void setupOfflineSnapshot(final DatabaseConnectionSource connectionSource)
      throws Exception {
    serializedCatalogFile = TestSerializeCatalogUtility.serializeCatalog(connectionSource);
    createDatabase();
  }

  @Test
  public void testOfflineWithConnection() throws Exception {

    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder().includeSchemas(Pattern.compile(".*"));
    final SchemaInfoLevelBuilder schemaInfoLevelBuilder =
        SchemaInfoLevelBuilder.builder().withInfoLevel(InfoLevel.maximum);
    final LoadOptionsBuilder loadOptionsBuilder =
        LoadOptionsBuilder.builder().withSchemaInfoLevelBuilder(schemaInfoLevelBuilder);
    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(limitOptionsBuilder.toOptions())
            .withLoadOptions(loadOptionsBuilder.toOptions());
    final SchemaTextOptionsBuilder textOptionsBuilder = SchemaTextOptionsBuilder.builder();
    textOptionsBuilder.showDatabaseInfo().showJdbcDriverInfo();

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("details");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptions);
    executable.setAdditionalConfiguration(textOptionsBuilder.toConfig());

    final String expectedResource = "testOfflineWithConnection.txt";
    assertThat(
        outputOf(executableExecution(getConnectionSource(), executable)),
        hasSameContentAs(classpathResource(expectedResource)));
  }

  @Test
  public void testOfflineLimitsNarrowProjectionWithoutChangingBaseline() throws Exception {

    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(
                LimitOptionsBuilder.builder()
                    .includeSchemas(Pattern.compile("PUBLIC\\.BOOKS"))
                    .toOptions());
    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("list");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptions);

    final Path outputFile = executableExecution(getConnectionSource(), executable);
    final String output = readString(outputFile, UTF_8);

    assertThat(output, containsString("PUBLIC.BOOKS.AUTHORS"));
    assertThat(output, not(containsString("PUBLIC.\"PUBLISHER SALES\"")));
    assertThat(executable.getCatalog().getTables(), hasSize(ALL_TABLE_COUNT));
  }

  private void createDatabase() throws Exception {
    final DatabaseConnector connector =
        DatabaseConnectorRegistry.getRegistry().getDatabaseConnector("offline");
    final String offlineDatabaseFile = serializedCatalogFile.toFile().toString();
    final DatabaseConnectionOptions connectionOptions =
        new DatabaseServerHostConnectionOptions(
            "offline", null, null, offlineDatabaseFile, Map.of());
    createConnectionSource(
        connector.newDatabaseConnectionSource(connectionOptions, new MultiUseUserCredentials()));
  }
}
