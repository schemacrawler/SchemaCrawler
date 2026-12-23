/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.tools.utility.SchemaCrawlerUtility.getCatalog;
import static us.fatehi.test.integration.utility.PostgreSQLTestUtility.newPostgreSQLContainer;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.test.utility.BaseAdditionalDatabaseTest;
import schemacrawler.test.utility.DisableLogging;
import us.fatehi.test.utility.extensions.HeavyDatabaseTest;

@DisableLogging
@HeavyDatabaseTest("postgresql")
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("A column that is repeated in an index or key")
public class PostgreSQLDuplicateKeyColumnTest extends BaseAdditionalDatabaseTest {

  @Container private final JdbcDatabaseContainer<?> dbContainer = newPostgreSQLContainer();

  @BeforeEach
  public void createDatabase() throws Exception {

    if (!dbContainer.isRunning()) {
      fail("Testcontainer for database is not available");
    }

    createDataSource(
        dbContainer.getJdbcUrl(), dbContainer.getUsername(), dbContainer.getPassword());

    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute("CREATE TABLE dup_columns (a integer NOT NULL, b integer NOT NULL)");
      stmt.execute("CREATE INDEX dup_index ON dup_columns (a, a)");
      stmt.execute("CREATE TABLE referenced (x integer, y integer, UNIQUE (x, y))");
      // Auto-commited
    }
  }

  @Test
  @DisplayName("is reported twice by the JDBC driver for an index")
  public void indexColumnsFromDriver() throws Exception {
    final List<String> indexColumns = new ArrayList<>();
    try (final Connection connection = getConnection();
        final ResultSet results =
            connection.getMetaData().getIndexInfo(null, "public", "dup_columns", false, false)) {
      while (results.next()) {
        if ("dup_index".equals(results.getString("INDEX_NAME"))) {
          indexColumns.add(
              results.getString("COLUMN_NAME") + ":" + results.getInt("ORDINAL_POSITION"));
        }
      }
    }

    assertThat(indexColumns, contains("a:1", "a:2"));
  }

  @Test
  @DisplayName("is kept once by SchemaCrawler, with the last position")
  public void indexColumnsFromSchemaCrawler() throws Exception {
    final Catalog catalog =
        getCatalog(getConnectionSource(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Schema schema = catalog.lookupSchema("public").orElseThrow();
    final Table table = catalog.lookupTable(schema, "dup_columns").orElseThrow();
    final Index index = table.lookupIndex("dup_index").orElseThrow();

    final List<String> indexColumns =
        index.getColumns().stream()
            .map(column -> column.getName() + ":" + column.getIndexOrdinalPosition())
            .toList();

    assertThat(indexColumns, contains("a:2"));
  }

  @Test
  @DisplayName("is rejected in primary and unique keys")
  public void keyColumnsRejected() throws Exception {
    assertAll(
        () -> assertRejected("ALTER TABLE dup_columns ADD PRIMARY KEY (a, a)"),
        () -> assertRejected("ALTER TABLE dup_columns ADD UNIQUE (a, a)"));
  }

  @Test
  @DisplayName("is accepted in a foreign key, with a referenced column for each position")
  public void foreignKeyColumnsFromSchemaCrawler() throws Exception {
    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute(
          "ALTER TABLE dup_columns ADD CONSTRAINT dup_fk"
              + " FOREIGN KEY (a, a) REFERENCES referenced (x, y)");
    }

    final Catalog catalog =
        getCatalog(getConnectionSource(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Schema schema = catalog.lookupSchema("public").orElseThrow();
    final Table table = catalog.lookupTable(schema, "dup_columns").orElseThrow();
    final ForeignKey foreignKey = table.getImportedForeignKeys().iterator().next();

    final List<String> columnReferences =
        foreignKey.getColumnReferences().stream()
            .map(
                reference ->
                    "%s->%s:%d"
                        .formatted(
                            reference.getForeignKeyColumn().getName(),
                            reference.getPrimaryKeyColumn().getName(),
                            reference.getKeySequence()))
            .toList();
    final List<String> constrainedColumns =
        foreignKey.getConstrainedColumns().stream()
            .map(column -> column.getName() + ":" + column.getTableConstraintOrdinalPosition())
            .toList();

    assertAll(
        () -> assertThat(columnReferences, contains("a->x:1", "a->y:2")),
        () -> assertThat(constrainedColumns, contains("a:2")));
  }

  private void assertRejected(final String sql) throws SQLException {
    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      assertThrows(SQLException.class, () -> stmt.execute(sql), sql);
    }
  }
}
