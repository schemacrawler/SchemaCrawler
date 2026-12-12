/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import schemacrawler.schemacrawler.InfoLevel;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.test.utility.BaseSqliteTest;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.tools.command.text.operation.options.OperationType;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptions;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptionsBuilder;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import us.fatehi.test.utility.extensions.ResolveTestContext;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.test.utility.extensions.TestContext;
import us.fatehi.utility.database.SqlScript;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@DisableLogging
@ResolveTestContext
public class SQLiteExecutableTest extends BaseSqliteTest {

  @Test
  @WithSystemProperty(key = "SC_SINGLE_THREADED", value = "true")
  public void count(final TestContext testContext) throws Exception {
    runWithContentComparison(
        testContext.testMethodFullName(), InfoLevel.minimum, OperationType.count.name());
  }

  @Test
  @WithSystemProperty(key = "SC_SINGLE_THREADED", value = "true")
  public void dump(final TestContext testContext) throws Exception {
    runWithContentComparison(
        testContext.testMethodFullName(), InfoLevel.standard, OperationType.dump.name());
  }

  @Test
  @WithSystemProperty(key = "SC_SINGLE_THREADED", value = "true")
  public void list(final TestContext testContext) throws Exception {
    runWithContentComparison(testContext.testMethodFullName(), InfoLevel.minimum, "list");
  }

  @Test
  @WithSystemProperty(key = "SC_SINGLE_THREADED", value = "true")
  public void tablesample(final TestContext testContext) throws Exception {
    runWithFileSizeCheck(InfoLevel.standard, OperationType.tablesample.name());
  }

  private void runExecutable(
      final InfoLevel infoLevel, final String command, final Consumer<Path> outputAssertion)
      throws Exception {
    final Path sqliteDbFile = createTestDatabase();
    final DatabaseConnectionSource connectionSource = createDataSourceFromFile(sqliteDbFile);

    // Temporary tables do not persist beyond a connection, so create one on this connection
    try (final Connection connection = connectionSource.get()) {
      SqlScript.executeScriptFromResource("/db/books/33_temp_tables_B.sql", connection);
    }

    final LoadOptionsBuilder loadOptionsBuilder =
        LoadOptionsBuilder.builder().withSchemaInfoLevel(infoLevel.toSchemaInfoLevel());
    final SchemaCrawlerOptions options =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(
                LimitOptionsBuilder.builder()
                    .tableTypes("TABLE", "VIEW", "VIRTUAL TABLE", "GLOBAL TEMPORARY")
                    .toOptions())
            .withLoadOptions(loadOptionsBuilder.toOptions());

    final SchemaTextOptions textOptions = SchemaTextOptionsBuilder.builder().noInfo().toOptions();

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable(command);
    executable.setSchemaCrawlerOptions(options);
    executable.setAdditionalConfiguration(SchemaTextOptionsBuilder.builder(textOptions).toConfig());

    final Path outputFile = executableExecution(connectionSource, executable);
    outputAssertion.accept(outputFile);
  }

  private void runWithContentComparison(
      final String currentMethodFullName, final InfoLevel infoLevel, final String command)
      throws Exception {
    final Consumer<Path> assertion =
        outputFile ->
            assertThat(
                outputOf(outputFile), hasSameContentAs(classpathResource(currentMethodFullName)));

    runExecutable(infoLevel, command, assertion);
  }

  private void runWithFileSizeCheck(final InfoLevel infoLevel, final String command)
      throws Exception {
    final Consumer<Path> assertion =
        outputFile -> {
          try {
            assertThat("Output file should exist", Files.exists(outputFile), is(true));
            assertThat("Output file should have content", Files.size(outputFile), greaterThan(0L));
          } catch (final IOException e) {
            throw new RuntimeException("Failed to check file size", e);
          }
        };

    runExecutable(infoLevel, command, assertion);
  }
}
