/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static com.github.stefanbirkner.systemlambda.SystemLambda.restoreSystemProperties;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.io.FileMatchers.anExistingFile;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static us.fatehi.test.utility.TestUtility.flattenCommandlineArgs;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.contentsOf;
import static us.fatehi.test.utility.extensions.FileHasContent.hasNoContent;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.Main;
import schemacrawler.schemacrawler.InfoLevel;
import schemacrawler.test.utility.BaseSqliteTest;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.tools.command.text.schema.options.PortableType;
import schemacrawler.tools.command.text.schema.options.TextOutputFormat;
import schemacrawler.tools.databaseconnector.DatabaseConnector;
import schemacrawler.tools.databaseconnector.DatabaseConnectorRegistry;
import schemacrawler.tools.options.OutputFormat;
import us.fatehi.test.utility.TestWriter;
import us.fatehi.test.utility.extensions.CaptureSystemStreams;
import us.fatehi.test.utility.extensions.CapturedSystemStreams;
import us.fatehi.test.utility.extensions.ResolveTestContext;
import us.fatehi.test.utility.extensions.TestContext;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.process.SystemExitException;

@CaptureSystemStreams
@ResolveTestContext
@DisableLogging
public class SqliteCommandlineTest extends BaseSqliteTest {

  private DatabaseConnector dbConnector;

  @BeforeEach
  public void setUpDatabaseConnector() {
    final DatabaseConnectorRegistry registry = DatabaseConnectorRegistry.getRegistry();
    dbConnector = registry.getDatabaseConnector("sqlite");
  }

  @Test
  public void testIdentifierQuoteString() throws Exception {

    assertThat(
        dbConnector
            .getSchemaRetrievalOptionsBuilder(/* connection */ null)
            .toOptions()
            .getIdentifierQuoteString(),
        is(""));

    final DatabaseConnectionSource connectionSource = createDataSourceInMemory();
    final Connection connection = connectionSource.get();
    assertThat(
        dbConnector
            .getSchemaRetrievalOptionsBuilder(connection)
            .toOptions()
            .getIdentifierQuoteString(),
        is("\""));
  }

  @Test
  public void testSqliteMain(final TestContext testContext) throws Exception {
    final OutputFormat outputFormat = TextOutputFormat.text;
    final TestWriter testout = new TestWriter();
    try (final TestWriter out = testout) {
      final Path sqliteDbFile = createTestDatabase();
      final Map<String, String> argsMap = new HashMap<>();
      argsMap.put("--server", "sqlite");
      argsMap.put("--database", sqliteDbFile.toString());
      argsMap.put("--no-info", Boolean.FALSE.toString());
      argsMap.put("--command", "details");
      argsMap.put("--table-types", "TABLE,VIEW,VIRTUAL TABLE");
      argsMap.put("--info-level", InfoLevel.maximum.name());
      argsMap.put("--output-file", out.toString());

      Main.main(flattenCommandlineArgs(argsMap));
    }
    final String expectedResource = testContext.testMethodName() + ".txt";
    assertThat(outputOf(testout), hasSameContentAs(classpathResource(expectedResource)));
  }

  @Test
  public void testSqliteMainList(final TestContext testContext) throws Exception {
    final TestWriter testout = new TestWriter();
    try (final TestWriter out = testout) {
      final Path sqliteDbFile = createTestDatabase();

      final Map<String, String> argsMap = new HashMap<>();
      argsMap.put("--server", "sqlite");
      argsMap.put("--database", sqliteDbFile.toString());
      argsMap.put("--no-info", Boolean.TRUE.toString());
      argsMap.put("--command", "list");
      argsMap.put("--table-types", "TABLE,VIEW,VIRTUAL TABLE");
      argsMap.put("--info-level", InfoLevel.minimum.name());
      argsMap.put("--output-file", out.toString());

      Main.main(flattenCommandlineArgs(argsMap));
    }

    final String expectedResource = testContext.testMethodName() + ".txt";
    assertThat(outputOf(testout), hasSameContentAs(classpathResource(expectedResource)));
  }

  @Test
  public void testSqliteMainMissingDatabase(final CapturedSystemStreams streams) throws Exception {

    final Path sqliteDbFile = Files.createTempFile("testSqliteMainMissingDatabase", ".db");
    Files.delete(sqliteDbFile);
    assertThat(
        "SQLite database should not exist before the test",
        sqliteDbFile.toFile(),
        not(anExistingFile()));

    final Map<String, String> argsMap = new HashMap<>();
    argsMap.put("--server", "sqlite");
    argsMap.put("--database", sqliteDbFile.toString());
    argsMap.put("--no-info", Boolean.TRUE.toString());
    argsMap.put("--command", "list");
    argsMap.put("--info-level", InfoLevel.minimum.name());

    restoreSystemProperties(
        () -> {
          System.setProperty("SC_EXIT_WITH_EXCEPTION", "true");
          assertThrows(SystemExitException.class, () -> Main.main(flattenCommandlineArgs(argsMap)));
        });

    assertThat(
        "An empty SQLite database should not be created when SchemaCrawler connects",
        sqliteDbFile.toFile(),
        not(anExistingFile()));

    assertThat(
        contentsOf(streams.err()),
        matchesPattern(
            Pattern.compile(
                ".*Could not connect to database \\{type=sqlite, host classification=INTERNAL,"
                    + " fingerprint=.*\\[LOW\\]\\}.*",
                Pattern.DOTALL)));
    assertThat(outputOf(streams.out()), hasNoContent());
  }

  @Test
  public void testSqlitePortable(final TestContext testContext) throws Exception {
    final TestWriter testout = new TestWriter();
    try (final TestWriter out = testout) {
      final Path sqliteDbFile = createTestDatabase();

      final Map<String, String> argsMap = new HashMap<>();
      argsMap.put("--server", "sqlite");
      argsMap.put("--database", sqliteDbFile.toString());
      argsMap.put("--no-info", Boolean.TRUE.toString());
      argsMap.put("--command", "schema");
      argsMap.put("--table-types", "TABLE,VIEW,VIRTUAL TABLE");
      argsMap.put("--info-level", InfoLevel.maximum.name());
      argsMap.put("--portable", PortableType.names.name());
      argsMap.put("--output-file", out.toString());

      Main.main(flattenCommandlineArgs(argsMap));
    }

    final String expectedResource = testContext.testMethodName() + ".txt";
    assertThat(outputOf(testout), hasSameContentAs(classpathResource(expectedResource)));
  }
}
