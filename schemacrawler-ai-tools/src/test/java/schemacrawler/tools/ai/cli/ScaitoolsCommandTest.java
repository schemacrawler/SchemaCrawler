/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schemacrawler.Version;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.utility.SerializedCatalogUtility;
import tools.jackson.databind.JsonNode;
import us.fatehi.utility.logging.LoggingConfig;
import us.fatehi.utility.readconfig.EnvironmentVariableConfig;

@WithTestDatabase
public class ScaitoolsCommandTest {

  private record Run(int exitCode, String out, String err) {}

  @TempDir private static Path tempDir;

  private static Path snapshotFile;

  @BeforeAll
  public static void createSnapshot(final Connection connection) throws IOException {
    snapshotFile = tempDir.resolve("snapshot.ser");
    try (final OutputStream out = new GZIPOutputStream(Files.newOutputStream(snapshotFile))) {
      SerializedCatalogUtility.saveCatalog(
          getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel), out);
    }
  }

  @Test
  @DisplayName("Lists 11 tools with their arguments, and not table sample")
  public void listTools() {
    final Run run = run(Map.of());

    assertThat(run.exitCode(), is(0));
    final JsonNode tools = mapper.readTree(run.out());
    final List<String> names = new ArrayList<>();
    for (final JsonNode tool : tools) {
      names.add(tool.path("name").asString());
      assertThat(tool.has("description"), is(true));
      assertThat(tool.has("inputSchema"), is(true));
    }
    assertThat(names, hasSize(11));
    assertThat(names, not(hasItem("table_sample")));
  }

  @Test
  @DisplayName("Excluded tools are not listed or run")
  public void excludedTools() {
    final Map<String, String> env = Map.of("SCHCRWLR_EXCLUDE_TOOLS", "lint,list");

    final Run listRun = run(env);
    assertThat(mapper.readTree(listRun.out()).size(), is(9));

    assertFailure(run(env, "--tool", "lint"), "excluded");
  }

  @Test
  @DisplayName("Prints the version and the help")
  public void versionAndHelp() {
    final Run version = run(Map.of(), "--version");
    assertThat(version.exitCode(), is(0));
    assertThat(version.out().strip(), is(Version.version().toString()));

    final Run help = run(Map.of(), "--help");
    assertThat(help.exitCode(), is(0));
    assertThat(help.out(), containsString("--tool-arguments"));
  }

  @Test
  @DisplayName("Standard output is one JSON value, with logging on")
  public void jsonResult() {
    final PrintStream systemOut = System.out;
    final ByteArrayOutputStream standardOut = new ByteArrayOutputStream();
    final int exitCode;
    try {
      // Capture the real standard output, so that anything printed outside the result is caught
      System.setOut(new PrintStream(standardOut, true, StandardCharsets.UTF_8));
      new LoggingConfig(Level.ALL);
      exitCode =
          ScaitoolsCommand.execute(
              new PrintWriter(System.out, false, StandardCharsets.UTF_8),
              new PrintWriter(new StringWriter()),
              (EnvironmentVariableConfig) Map::of,
              "--snapshot-file",
              snapshotFile.toString(),
              "--tool",
              "list");
    } finally {
      System.setOut(systemOut);
      new LoggingConfig(Level.OFF);
    }

    assertThat(exitCode, is(0));
    assertThat(mapper.readTree(standardOut.toString(StandardCharsets.UTF_8)).isObject(), is(true));
  }

  @Test
  @DisplayName("Lint reports lints from a snapshot")
  public void lint() {
    final Run run = runOnSnapshot("lint");

    assertThat(run.exitCode(), is(0));
    assertThat(run.out(), containsString("linter-id"));
  }

  @Test
  @DisplayName("Diagram prints text")
  public void diagram() throws IOException {
    final Path argumentsFile = argumentsFile("{\"diagram_type\": \"MERMAID\"}");

    final Run run = runOnSnapshot("diagram", "--tool-arguments", argumentsFile.toString());

    assertThat(run.exitCode(), is(0));
    assertThat(run.out(), containsString("erDiagram"));
  }

  @Test
  @DisplayName("Missing and damaged snapshot files")
  public void badSnapshot() throws IOException {
    final Path damagedFile = Files.writeString(tempDir.resolve("damaged.ser"), "not a snapshot");

    assertFailure(run(Map.of(), "--tool", "list"), "--command=serialize");
    assertFailure(
        run(Map.of(), "--tool", "list", "--snapshot-file", tempDir.resolve("none.ser").toString()),
        "--command=serialize");
    assertFailure(
        run(Map.of(), "--tool", "list", "--snapshot-file", damagedFile.toString()),
        "--command=serialize");
  }

  @Test
  @DisplayName("Arguments that cannot be used")
  public void badArguments() throws IOException {
    final Path unknownArgument = argumentsFile("{\"no_such_argument\": 1}");

    assertFailure(runOnSnapshot("list", "--tool-arguments", "{}"), "Save the JSON to a file");
    assertFailure(
        runOnSnapshot("list", "--tool-arguments", tempDir.resolve("none.json").toString()),
        "Cannot find or open the arguments file");
    assertFailure(
        runOnSnapshot("list", "--tool-arguments", unknownArgument.toString()),
        "database_object_name");
  }

  @Test
  @DisplayName("Unknown and connection-only tools are refused")
  public void refusedTools() {
    assertFailure(runOnSnapshot("no_such_tool"), "describe_tables");
    assertFailure(runOnSnapshot("table_sample"), "needs a live database connection");
  }

  @Test
  @DisplayName("A failing tool writes only to standard error")
  public void failingTool() throws IOException {
    final Path argumentsFile =
        argumentsFile(
            "{\"source_table_name\": \"NO_SUCH_TABLE\", \"target_table_name\": \"AUTHORS\"}");

    assertFailure(
        runOnSnapshot("table_path", "--tool-arguments", argumentsFile.toString()),
        "No table matches");
  }

  @Test
  @DisplayName("Required arguments cannot be left out")
  public void missingArguments() {
    assertFailure(runOnSnapshot("list_members_of_tables"), "member_type");
    assertFailure(runOnSnapshot("table_path"), "source_table_name, target_table_name");
  }

  @Test
  @DisplayName("An unknown option exits with 1")
  public void unknownOption() {
    final Run run = run(Map.of(), "--no-such-option");

    assertThat(run.exitCode(), is(1));
    assertThat(run.out(), is(""));
    assertThat(run.err(), startsWith("Unknown option"));
  }

  private Path argumentsFile(final String json) throws IOException {
    return Files.writeString(Files.createTempFile(tempDir, "arguments", ".json"), json);
  }

  private void assertFailure(final Run run, final String message) {
    assertThat(run.exitCode(), is(1));
    assertThat(run.out(), is(""));
    assertThat(run.err(), containsString(message));
  }

  private Run run(final Map<String, String> env, final String... args) {
    final StringWriter out = new StringWriter();
    final StringWriter err = new StringWriter();
    final int exitCode =
        ScaitoolsCommand.execute(
            new PrintWriter(out),
            new PrintWriter(err),
            (EnvironmentVariableConfig) () -> env,
            args);
    return new Run(exitCode, out.toString(), err.toString());
  }

  private Run runOnSnapshot(final String toolName, final String... moreArgs) {
    final List<String> args =
        new ArrayList<>(List.of("--snapshot-file", snapshotFile.toString(), "--tool", toolName));
    args.addAll(List.of(moreArgs));
    return run(Map.of(), args.toArray(new String[0]));
  }
}
