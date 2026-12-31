/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.lint;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.utility.TableRowCountsUtility.TABLE_ROW_COUNT_KEY;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.lint.config.LinterConfig;
import schemacrawler.tools.lint.config.LinterConfigs;
import schemacrawler.tools.offline.jdbc.OfflineConnectionUtility;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class OfflineLintTest {

  private static final String TABLE_EMPTY = "schemacrawler.tools.linter.LinterTableEmpty";
  private static final String TABLE_SQL = "schemacrawler.tools.linter.LinterTableSql";
  private static final String CATALOG_SQL = "schemacrawler.tools.linter.LinterCatalogSql";

  @Test
  @DisplayName("Configured SQL linters fail on a snapshot, without exceeding thresholds")
  public void configuredSqlLinters(final Connection connection) throws Exception {
    final LinterConfigs linterConfigs = newLinterConfigs();
    linterConfigs.add(sqlLinterConfig(TABLE_SQL));
    linterConfigs.add(sqlLinterConfig(CATALOG_SQL));
    final Linters linters = new Linters(linterConfigs, false);

    final Catalog catalog = loadCatalog(connection);
    lintOffline(linters, catalog);

    assertThat(
        messages(linters),
        containsInAnyOrder(
            "test lint: check failed, it needs a database connection",
            "test lint: check failed, it needs a database connection"));
    assertThat(linters.exceedsThreshold(), is(false));
    assertThat(linters.getLintSummary(), is(""));
  }

  @Test
  @DisplayName("Without row counts, the empty table check fails once")
  public void emptyTablesWithoutRowCounts(final Connection connection) throws Exception {
    final Linters linters = new Linters(newLinterConfigs(), true);

    lintOffline(linters, loadCatalog(connection));

    assertThat(
        messagesFrom(linters, TABLE_EMPTY),
        contains("empty table: check failed, row counts are not loaded"));
    assertThat(messagesFrom(linters, TABLE_SQL), is(empty()));
    assertThat(messagesFrom(linters, CATALOG_SQL), is(empty()));
  }

  @Test
  @DisplayName("With row counts, empty tables are found on a snapshot")
  public void emptyTablesWithRowCounts(final Connection connection) throws Exception {
    final Catalog catalog = loadCatalog(connection);
    Table emptyTable = null;
    for (final Table table : catalog.getTables()) {
      final boolean isAuthors = "PUBLIC.BOOKS.AUTHORS".equalsIgnoreCase(table.getFullName());
      table.setAttribute(TABLE_ROW_COUNT_KEY, isAuthors ? 0L : 1L);
      if (isAuthors) {
        emptyTable = table;
      }
    }
    final Linters linters = new Linters(newLinterConfigs(), true);

    lintOffline(linters, catalog);

    assertThat(messagesFrom(linters, TABLE_EMPTY), contains("empty table"));
    assertThat(
        linters.getLints().getLints(emptyTable).stream()
            .anyMatch(lint -> TABLE_EMPTY.equals(lint.getLinterId())),
        is(true));
  }

  @Test
  @DisplayName("Without any connection, SQL linters fail in the same way as on a snapshot")
  public void sqlLintersWithoutConnection(final Connection connection) throws Exception {
    final LinterConfigs linterConfigs = newLinterConfigs();
    linterConfigs.add(sqlLinterConfig(TABLE_SQL));
    linterConfigs.add(sqlLinterConfig(CATALOG_SQL));
    final Linters linters = new Linters(linterConfigs, false);

    linters.initialize(LinterRegistry.getRegistry());
    linters.setCatalog(loadCatalog(connection));
    linters.lint();

    assertThat(
        messages(linters),
        containsInAnyOrder(
            "test lint: check failed, it needs a database connection",
            "test lint: check failed, it needs a database connection"));
    assertThat(linters.exceedsThreshold(), is(false));
  }

  private void lintOffline(final Linters linters, final Catalog catalog) throws Exception {
    // The stand-in connection needs a snapshot file that is not empty
    final Path snapshotFile = Files.createTempFile("sc_offline_lint", ".ser");
    Files.writeString(snapshotFile, "snapshot");
    final DatabaseConnectionSource connectionSource = mock(DatabaseConnectionSource.class);
    when(connectionSource.get())
        .thenAnswer(invocation -> OfflineConnectionUtility.newOfflineConnection(snapshotFile));

    linters.initialize(LinterRegistry.getRegistry());
    linters.setCatalog(catalog);
    linters.setConnectionSource(connectionSource);
    linters.lint();
  }

  private Catalog loadCatalog(final Connection connection) throws Exception {
    return getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  private List<String> messages(final Linters linters) {
    return linters.getLints().stream().map(Lint::getMessage).toList();
  }

  private List<String> messagesFrom(final Linters linters, final String linterId) {
    return linters.getLints().stream()
        .filter(lint -> lint.getLinterId().equals(linterId))
        .map(Lint::getMessage)
        .toList();
  }

  private LinterConfigs newLinterConfigs() {
    return new LinterConfigs(ConfigUtility.newConfig());
  }

  private LinterConfig sqlLinterConfig(final String linterId) {
    return new LinterConfig(
        linterId,
        true,
        LintSeverity.high,
        0,
        ".*",
        "",
        ".*",
        "",
        Map.of("message", "test lint", "sql", "SELECT 'lint'"));
  }
}
