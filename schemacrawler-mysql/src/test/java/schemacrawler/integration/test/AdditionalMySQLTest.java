/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.schemacrawler.MetadataRetrievalStrategy.data_dictionary_all;
import static schemacrawler.schemacrawler.SchemaInfoMetadataRetrievalStrategy.tableColumnsRetrievalStrategy;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static us.fatehi.test.integration.utility.MySQLTestUtility.newMySQLContainer;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import schemacrawler.crawl.SchemaCrawler;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.semantic.command.RdfOutputFormat;
import schemacrawler.test.utility.BaseAdditionalDatabaseTest;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptions;
import schemacrawler.tools.command.text.schema.options.SchemaTextOptionsBuilder;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.utility.DatabaseConnectorUtility;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import us.fatehi.test.integration.utility.MySQLTestUtility;
import us.fatehi.test.utility.TestWriter;
import us.fatehi.test.utility.extensions.HeavyDatabaseTest;
import us.fatehi.test.utility.extensions.ResolveTestContext;
import us.fatehi.test.utility.extensions.TestContext;
import us.fatehi.utility.database.SqlScript;

@DisableLogging
@HeavyDatabaseTest("mysql")
@Testcontainers(disabledWithoutDocker = true)
@ResolveTestContext
public class AdditionalMySQLTest extends BaseAdditionalDatabaseTest {

  @Container
  private static final JdbcDatabaseContainer<?> dbContainer =
      newMySQLContainer().withUsername("schemacrawler");

  @Test
  public void columnWithEnum(final TestContext testContext) throws Exception {

    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute("CREATE TABLE shirts (name VARCHAR(40), size ENUM('small', 'medium', 'large'))");
      // Auto-commited
    }

    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder().includeSchemas(schema -> List.of("test").contains(schema));
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
            limitOptionsBuilder.toOptions());

    final SchemaTextOptionsBuilder textOptionsBuilder = SchemaTextOptionsBuilder.builder();
    textOptionsBuilder.noInfo();
    final SchemaTextOptions textOptions = textOptionsBuilder.toOptions();

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("details");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptions);
    executable.setAdditionalConfiguration(SchemaTextOptionsBuilder.builder(textOptions).toConfig());

    assertThat(
        outputOf(executableExecution(getConnectionSource(), executable)),
        hasSameContentAs(classpathResource(testContext.testMethodFullName())));

    // Additional programmatic test
    final Catalog catalog = executable.getCatalog();
    final Schema schema = catalog.lookupSchema("test").orElse(null);
    assertThat(schema, notNullValue());
    final Table table = catalog.lookupTable(schema, "shirts").orElse(null);
    assertThat(table, notNullValue());

    final Column nameColumn = table.lookupColumn("name").orElse(null);
    assertThat(nameColumn, notNullValue());
    final List<String> nameEnumValues = nameColumn.getColumnDataType().getEnumValues();
    assertThat(nameEnumValues, is(empty()));

    final Column sizeColumn = table.lookupColumn("size").orElse(null);
    assertThat(sizeColumn, notNullValue());
    final List<String> enumValues = sizeColumn.getColumnDataType().getEnumValues();
    assertThat(enumValues, containsInAnyOrder("small", "medium", "large"));
  }

  @Test
  public void rdfCommandWritesEnumValues() throws Exception {
    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute("CREATE TABLE enum_values (mood ENUM('sad', 'ok', 'happy'))");
    }

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("rdf");
    executable.setSchemaCrawlerOptions(schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Path outputFile =
        executableExecution(getConnectionSource(), executable, RdfOutputFormat.turtle);
    final String output = Files.readString(outputFile);

    assertThat(output, containsString("sh:in"));
    assertThat(output, containsString("\"sad\""));
    assertThat(output, containsString("\"ok\""));
    assertThat(output, containsString("\"happy\""));
  }

  @Test
  public void enumValuesWithBackslashMatchStoredValues() throws Exception {
    final String backslashValue = "back\\slash";
    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute("CREATE TABLE enum_backslash (mood ENUM('plain', 'back\\\\slash'))");
      try (final PreparedStatement insert =
          connection.prepareStatement("INSERT INTO enum_backslash VALUES (?)")) {
        insert.setString(1, "plain");
        insert.executeUpdate();
        insert.setString(1, backslashValue);
        insert.executeUpdate();
      }
    }

    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(
            getConnectionSource(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final Schema schema = catalog.lookupSchema("test").orElseThrow();
    final Table table = catalog.lookupTable(schema, "enum_backslash").orElseThrow();
    final List<String> enumValues =
        table.lookupColumn("mood").orElseThrow().getColumnDataType().getEnumValues();
    final List<String> storedValues = new ArrayList<>();
    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement();
        final ResultSet results =
            stmt.executeQuery("SELECT mood FROM enum_backslash ORDER BY mood")) {
      while (results.next()) {
        storedValues.add(results.getString(1));
      }
    }

    assertThat(enumValues, is(storedValues));
  }

  @BeforeEach
  public void createDatabase() {

    if (!dbContainer.isRunning()) {
      fail("Testcontainer for database is not available");
    }

    // IMPORTANT: Use root user, since permissions are not granted to the new databases created by
    // the script. Also do not verify the server, and allow public key retrieval
    final Map<String, String> urlx = MySQLTestUtility.urlx();
    urlx.put("verifyServerCertificate", "false");
    urlx.put("allowPublicKeyRetrieval", "true");

    final String connectionUrl = dbContainer.getJdbcUrl();
    createDataSource(connectionUrl, "root", dbContainer.getPassword(), urlx);
  }

  @Test
  @DisplayName("Issue #252 - Retrieve table and columns names with a dot in them")
  public void dotName() throws Exception {

    try (final Connection connection = getConnection();
        final Statement stmt = connection.createStatement(); ) {
      stmt.execute("CREATE TABLE `test.abc` (`a.b` INT(11) DEFAULT NULL)");
      // Auto-commited
    }

    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

    final SchemaRetrievalOptionsBuilder schemaRetrievalOptionsBuilder =
        SchemaRetrievalOptionsBuilder.builder()
            .fromOptions(
                DatabaseConnectorUtility.matchSchemaRetrievalOptions(getConnectionSource()))
            .with(tableColumnsRetrievalStrategy, data_dictionary_all);
    final SchemaRetrievalOptions schemaRetrievalOptions = schemaRetrievalOptionsBuilder.toOptions();

    final SchemaCrawler schemaCrawler =
        new SchemaCrawler(getConnectionSource(), schemaRetrievalOptions, schemaCrawlerOptions);
    final Catalog catalog = schemaCrawler.crawl();

    final Schema schema = catalog.lookupSchema("test").orElse(null);
    assertThat(schema, notNullValue());
    final Table table = catalog.lookupTable(schema, "test.abc").orElse(null);
    assertThat(table, notNullValue());
    final Column column = table.lookupColumn("a.b").orElse(null);
    assertThat(column, notNullValue());
  }

  @Test
  @DisplayName("Issue #2065 - Verify that constraint names are scoped within a table")
  public void duplicateNames(final TestContext testContext) throws Exception {

    // Note: The database connection needs to be closed for the new schemas to be recognized
    try (final Connection connection = getConnection()) {
      SqlScript.executeScriptFromResource("/duplicate_names.sql", connection);
      // Auto-commited
    }

    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder()
            .includeSchemas(schema -> List.of("duplicate_names").contains(schema));
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withLimitOptions(
            limitOptionsBuilder.toOptions());

    final Catalog catalog =
        SchemaCrawlerUtility.getCatalog(getConnectionSource(), schemaCrawlerOptions);

    final TestWriter testout = new TestWriter();
    try (final TestWriter out = testout) {
      for (final Table table : catalog.getTables()) {
        out.println("- [table] %s".formatted(table.getFullName()));
        for (final TableConstraint tableConstraint : table.getTableConstraints()) {
          out.println("  - [%s] %s".formatted(tableConstraint.getType(), tableConstraint.key()));
          for (final TableConstraintColumn tableConstraintColumn :
              tableConstraint.getConstrainedColumns()) {
            out.println("    - [column] %s".formatted(tableConstraintColumn.getFullName()));
          }
        }
      }
    }
    assertThat(
        outputOf(testout), hasSameContentAs(classpathResource(testContext.testMethodFullName())));
  }
}
