/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.core.IsEqual.equalTo;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.serialize.CatalogSerializationTestUtility.assertJavaSerializationRoundTrip;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.tools.utility.SchemaCrawlerUtility.getCatalog;
import static us.fatehi.test.integration.utility.PostgreSQLTestUtility.newPostgreSQLContainer;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;
import static us.fatehi.test.utility.extensions.FileHasContent.text;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaInfoLevelBuilder;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.server.postgresql.PostgreSQLDatabaseConnector;
import schemacrawler.test.utility.BaseAdditionalDatabaseTest;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.tools.command.text.schema.options.PortableType;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptions;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptionsBuilder;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import us.fatehi.test.utility.extensions.HeavyDatabaseTest;
import us.fatehi.test.utility.extensions.ResolveTestContext;
import us.fatehi.test.utility.extensions.TestContext;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;
import us.fatehi.utility.property.Property;
import us.fatehi.utility.string.ObjectToStringFunction;

@DisableLogging
@HeavyDatabaseTest("postgresql")
@Testcontainers(disabledWithoutDocker = true)
@ResolveTestContext
public class PostgreSQLTest extends BaseAdditionalDatabaseTest {

  @Container private final JdbcDatabaseContainer<?> dbContainer = newPostgreSQLContainer();

  @BeforeEach
  public void createDatabase() {

    if (!dbContainer.isRunning()) {
      fail("Testcontainer for database is not available");
    }

    createDataSource(
        dbContainer.getJdbcUrl(), dbContainer.getUsername(), dbContainer.getPassword());

    createDatabase("/postgresql.scripts.txt");
  }

  @Test
  @DisplayName("Columns of CHECK constraints are reported")
  public void testCheckConstraintColumns() throws Exception {
    try (final Connection connection = getConnection();
        final Statement statement = connection.createStatement()) {
      statement.execute(
          "CREATE TABLE books.two_columns (a integer, b integer, CONSTRAINT ck_two CHECK (a < b))");
    }

    final Catalog catalog =
        getCatalog(getConnectionSource(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);

    assertAll(
        () ->
            assertThat(
                constrainedColumns(catalog, "authors", "ck_authors_state"), contains("state")),
        () ->
            assertThat(
                constrainedColumns(catalog, "two_columns", "ck_two"),
                containsInAnyOrder("a", "b")));
  }

  @Test
  public void testConnectionInitialization() throws Exception {
    try (final Connection connection = getConnection()) {
      final PostgreSQLDatabaseConnector connector = new PostgreSQLDatabaseConnector();
      final DatabaseConnectionSource connectionSource =
          DatabaseConnectionSources.fromConnection(connection);
      connectionSource.withConnectionInitializer(
          connector
              .getSchemaRetrievalOptionsBuilder(connection)
              .toOptions()
              .getConnectionInitializer());

      connection.setSchema("books");
      for (int borrow = 0; borrow < 2; borrow++) {
        try (final Connection borrowedConnection = connectionSource.get();
            final Statement statement = borrowedConnection.createStatement()) {
          try (final ResultSet results = statement.executeQuery("SHOW search_path")) {
            assertThat(results.next(), is(true));
            assertThat(results.getString(1), is("\"$user\", public"));
          }
          borrowedConnection.setSchema("books");
        }
      }
    }
  }

  @Test
  public void testPostgreSQLPortable(final TestContext testContext) throws Exception {
    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder()
            .includeSchemas(new RegularExpressionInclusionRule("books"))
            .includeAllSequences()
            .includeAllSynonyms()
            .includeAllRoutines()
            .tableTypes("TABLE,VIEW,MATERIALIZED VIEW,FOREIGN TABLE");
    final LoadOptionsBuilder loadOptionsBuilder =
        LoadOptionsBuilder.builder().withSchemaInfoLevel(SchemaInfoLevelBuilder.maximum());
    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(limitOptionsBuilder.toOptions())
            .withLoadOptions(loadOptionsBuilder.toOptions());

    final SchemaTextOptionsBuilder textOptionsBuilder = SchemaTextOptionsBuilder.builder();
    textOptionsBuilder.noInfo().portable(PortableType.broad);
    final SchemaTextOptions textOptions = textOptionsBuilder.toOptions();
    final Config config = SchemaTextOptionsBuilder.builder(textOptions).toConfig();

    // -- Schema output tests for "details" command
    final SchemaCrawlerExecutable executableDetails = new SchemaCrawlerExecutable("schema");
    executableDetails.setSchemaCrawlerOptions(schemaCrawlerOptions);
    executableDetails.setAdditionalConfiguration(config);

    final String expectedResource = testContext.testMethodName() + ".txt";
    assertThat(
        outputOf(executableExecution(getConnectionSource(), executableDetails)),
        hasSameContentAs(classpathResource(expectedResource)));
  }

  @Test
  public void testPostgreSQLWithConnection(final TestContext testContext) throws Exception {
    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder()
            .includeSchemas(new RegularExpressionInclusionRule("books"))
            .includeAllSequences()
            .includeAllSynonyms()
            .includeAllRoutines()
            .tableTypes("TABLE,VIEW,MATERIALIZED VIEW,FOREIGN TABLE");
    final LoadOptionsBuilder loadOptionsBuilder =
        LoadOptionsBuilder.builder().withSchemaInfoLevel(SchemaInfoLevelBuilder.maximum());
    final SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(limitOptionsBuilder.toOptions())
            .withLoadOptions(loadOptionsBuilder.toOptions());

    final SchemaTextOptionsBuilder textOptionsBuilder = SchemaTextOptionsBuilder.builder();
    textOptionsBuilder.showDatabaseInfo().showJdbcDriverInfo();
    final SchemaTextOptions textOptions = textOptionsBuilder.toOptions();

    // -- Schema output tests for "details" command
    final SchemaCrawlerExecutable executableDetails = new SchemaCrawlerExecutable("details");
    executableDetails.setSchemaCrawlerOptions(schemaCrawlerOptions);
    executableDetails.setAdditionalConfiguration(
        SchemaTextOptionsBuilder.builder(textOptions).toConfig());

    final String expectedResultsResource = "%s.txt".formatted(testContext.testMethodName());
    assertThat(
        outputOf(executableExecution(getConnectionSource(), executableDetails)),
        hasSameContentAs(classpathResource(expectedResultsResource)));

    // -- Additional catalog tests
    final Catalog catalog = executableDetails.getCatalog();

    final Table table = catalog.lookupTable(new SchemaReference(null, "books"), "authors").get();

    final Map<String, Map<?, ?>> tableMap = new HashMap<>();
    tableMap.put(table.getFullName(), table.getAttributes());
    assertThat(
        outputOf(text(new ObjectToStringFunction().apply(tableMap))),
        hasSameContentAs(classpathResource("tableAttributes.json")));

    final Column column = table.lookupColumn("firstname").get();
    assertThat(column.getPrivileges(), is(not(empty())));

    final List<Property> serverInfo = new ArrayList<>(catalog.getDatabaseInfo().getServerInfo());
    assertThat(serverInfo.size(), equalTo(9));

    assertJavaSerializationRoundTrip(catalog);
  }

  private List<String> constrainedColumns(
      final Catalog catalog, final String tableName, final String constraintName) {
    final Table table =
        catalog.lookupTable(new SchemaReference(null, "books"), tableName).orElseThrow();
    final TableConstraint constraint =
        table.getTableConstraints().stream()
            .filter(tableConstraint -> tableConstraint.getName().equals(constraintName))
            .findFirst()
            .orElseThrow();
    return constraint.getConstrainedColumns().stream().map(TableConstraintColumn::getName).toList();
  }
}
