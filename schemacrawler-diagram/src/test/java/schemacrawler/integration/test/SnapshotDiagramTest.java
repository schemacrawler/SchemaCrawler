/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.IdentifierQuotingStrategy;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.offline.jdbc.OfflineConnectionUtility;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptionsBuilder;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.SerializedCatalogUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;

@WithTestDatabase
public class SnapshotDiagramTest {

  @TempDir private Path tempDir;

  private SchemaRetrievalOptions schemaRetrievalOptions;
  private Path snapshotFile;

  @BeforeEach
  public void createSnapshot(final DatabaseConnectionSource connectionSource) throws Exception {
    // A quote string that is not the default, so that default rules give different names
    try (final Connection connection = connectionSource.get()) {
      schemaRetrievalOptions =
          SchemaRetrievalOptionsBuilder.builder()
              .withIdentifierQuoteString("`")
              .fromConnnection(connection)
              .toOptions();
    }
    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(
            connectionSource,
            schemaRetrievalOptions,
            schemaCrawlerOptionsWithMaximumSchemaInfoLevel,
            ConfigUtility.newConfig());

    snapshotFile = tempDir.resolve("snapshot.ser");
    try (final OutputStream out =
        new GZIPOutputStream(
            Files.newOutputStream(snapshotFile, WRITE, CREATE, TRUNCATE_EXISTING))) {
      SerializedCatalogUtility.saveCatalog(catalog, out);
    }
  }

  @ParameterizedTest
  @EnumSource(
      value = IdentifierQuotingStrategy.class,
      names = {"quote_all", "quote_if_special_characters_and_reserved_words"})
  @DisplayName("Text and scdot output from a snapshot have the same names as a live run")
  public void sameAsLive(
      final IdentifierQuotingStrategy strategy, final DatabaseConnectionSource connectionSource)
      throws Exception {
    for (final String outputFormat : new String[] {"text", "scdot"}) {
      final SchemaCrawlerExecutable liveExecutable = newExecutable(strategy);
      liveExecutable.setSchemaRetrievalOptions(schemaRetrievalOptions);
      final String live =
          Files.readString(executableExecution(connectionSource, liveExecutable, outputFormat));

      final String snapshot =
          Files.readString(
              executableExecution(
                  offlineConnectionSource(), newExecutable(strategy), outputFormat));

      assertThat(outputFormat, snapshot, is(live));
      assertThat(outputFormat, snapshot, containsString("Global Counts"));
    }
  }

  @Test
  @Tag("graphviz")
  @DisplayName("A PNG diagram is drawn from a snapshot")
  public void png() throws Exception {
    final Path diagramFile = tempDir.resolve("snapshot.png");
    final SchemaCrawlerExecutable executable = newExecutable(IdentifierQuotingStrategy.quote_all);
    executable.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFormatValue("png")
            .withOutputFile(diagramFile)
            .toOptions());
    executable.setConnectionSource(offlineConnectionSource());

    executable.execute();

    assertThat(Files.size(diagramFile), is(greaterThan(0L)));
  }

  private SchemaCrawlerExecutable newExecutable(final IdentifierQuotingStrategy strategy) {
    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("schemacrawler.format.no_schemacrawler_info", true);
    additionalConfig.put("schemacrawler.format.hide_implicit_association_names", true);
    additionalConfig.put("schemacrawler.format.identifier_quoting_strategy", strategy.name());

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("schema");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    executable.setAdditionalConfiguration(additionalConfig);
    return executable;
  }

  private DatabaseConnectionSource offlineConnectionSource() throws Exception {
    return DatabaseConnectionSources.fromConnection(
        OfflineConnectionUtility.newOfflineConnection(snapshotFile));
  }
}
