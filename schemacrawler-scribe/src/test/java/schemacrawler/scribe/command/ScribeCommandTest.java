/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.scribe.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.scribe.command.options.ScribeOptionsBuilder;
import schemacrawler.test.utility.StubExecutionState;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.offline.jdbc.OfflineConnectionUtility;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptionsBuilder;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.SerializedCatalogUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;

@WithTestDatabase
public class ScribeCommandTest {

  @Test
  public void executeThrowsWhenFormatIsNotSupported(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path zipFile = tempDir.resolve("out.zip");

    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(zipFile)
            .withOutputFormatValue("stub")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().toOptions());

    final ExecutionRuntimeException exception =
        assertThrows(ExecutionRuntimeException.class, command::execute);
    assertThat(exception.getMessage(), containsString("Generate a database schema report bundle"));
    assertThat(Files.exists(zipFile), is(false));
  }

  @Test
  public void executeWithExpandedOutputWritesDirectoryTree(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path outputDir = tempDir.resolve("out-dir");

    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(outputDir)
            .withOutputFormatValue("stub")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().withExpandedOutput(true).toOptions());

    final ExecutionRuntimeException exception =
        assertThrows(ExecutionRuntimeException.class, command::execute);
    assertThat(exception.getMessage(), containsString("Generate a database schema report bundle"));

    assertThat(Files.exists(outputDir), is(false));
    assertThat(Files.exists(tempDir.resolve("out-dir.zip")), is(false));
  }

  @Test
  public void executeThrowsWhenNoRendererMatches(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir) {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(tempDir.resolve("out.zip"))
            .withOutputFormatValue("no-such-format")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().toOptions());

    assertThrows(ExecutionRuntimeException.class, command::execute);
  }

  @Test
  public void executeWithLintEnabledNeedsNoConnection(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir) {
    final ScribeCommand command = new ScribeCommand();
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    command.setCatalog(catalog);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(tempDir.resolve("out.zip"))
            .withOutputFormatValue("stub")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().withIncludeLint(true).toOptions());

    final ExecutionRuntimeException exception =
        assertThrows(ExecutionRuntimeException.class, command::execute);
    assertThat(exception.getMessage(), containsString("Generate a database schema report bundle"));
  }

  @Test
  public void executeWithZipOutputWritesZipBundle(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path outputPath = tempDir.resolve("out");
    final Path zipPath = tempDir.resolve("out.zip");

    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setERModel(new StubExecutionState(catalog).getERModel());
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(outputPath)
            .withOutputFormatValue("okf")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().toOptions());

    command.execute();

    assertThat(Files.exists(zipPath), is(true));
    assertThat(Files.isRegularFile(zipPath), is(true));
    assertThat(Files.exists(outputPath), is(false));
    try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
      assertThat(zipFile.getEntry("index.md") != null, is(true));
    }
  }

  @Test
  public void executeWithExpandedOutputWritesDirectoryBundle(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path outputDir = tempDir.resolve("out-dir");

    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setERModel(new StubExecutionState(catalog).getERModel());
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(outputDir)
            .withOutputFormatValue("okf")
            .toOptions());
    command.configure(ScribeOptionsBuilder.builder().withExpandedOutput(true).toOptions());

    command.execute();

    assertThat(Files.exists(outputDir), is(true));
    assertThat(Files.isDirectory(outputDir), is(true));
    assertThat(Files.exists(outputDir.resolve("index.md")), is(true));
    assertThat(Files.exists(tempDir.resolve("out-dir.zip")), is(false));
  }

  @Test
  @DisplayName("Lint report from a snapshot needs no database")
  public void executeWithLintOnSnapshot(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path snapshotFile = tempDir.resolve("snapshot.ser");
    try (OutputStream out = Files.newOutputStream(snapshotFile)) {
      SerializedCatalogUtility.saveCatalog(catalog, out);
    }
    final Catalog snapshot;
    try (InputStream in = Files.newInputStream(snapshotFile)) {
      snapshot = SerializedCatalogUtility.readCatalog(in);
    }

    final String lintReport =
        lintReport(
            snapshot,
            DatabaseConnectionSources.fromConnection(
                OfflineConnectionUtility.newOfflineConnection(snapshotFile)),
            tempDir.resolve("offline"));

    assertThat(lintReport, containsString("row counts are not loaded"));
  }

  @Test
  @DisplayName("With row counts, the lint report is the same with and without a database")
  public void executeWithLintAndRowCounts(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Config config = ConfigUtility.newConfig();
    config.put("load-row-counts", true);
    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(
            connectionSource,
            SchemaRetrievalOptionsBuilder.newSchemaRetrievalOptions(),
            schemaCrawlerOptionsWithMaximumSchemaInfoLevel,
            config);

    final String live = lintReport(catalog, connectionSource, tempDir.resolve("live"));
    final String noConnection = lintReport(catalog, null, tempDir.resolve("no-connection"));

    assertThat(live, containsString("empty table"));
    assertThat(live, not(containsString("row counts are not loaded")));
    assertThat(noConnection, is(live));
  }

  private String lintReport(
      final Catalog catalog, final DatabaseConnectionSource connectionSource, final Path outputDir)
      throws Exception {
    final ScribeCommand command = new ScribeCommand();
    command.setCatalog(catalog);
    command.setERModel(new StubExecutionState(catalog).getERModel());
    if (connectionSource != null) {
      command.setConnectionSource(connectionSource);
    }
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(outputDir)
            .withOutputFormatValue("okf")
            .toOptions());
    command.configure(
        ScribeOptionsBuilder.builder().withIncludeLint(true).withExpandedOutput(true).toOptions());

    command.execute();

    return Files.readString(outputDir.resolve("reports/lint.md"));
  }
}
