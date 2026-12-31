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
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.Version;
import schemacrawler.serialization.SnapshotFile;
import schemacrawler.test.utility.WithTestDatabase;
import tools.jackson.databind.JsonNode;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.utility.logging.LoggingConfig;

@WithTestDatabase
public class ScaitoolsCommandLineTest {

  private record Run(int exitCode, String out, String err) {}

  @TempDir private static Path tempDir;

  private static Path snapshotFile;

  @BeforeAll
  public static void createSnapshot(final Connection connection) throws IOException {
    snapshotFile = tempDir.resolve("snapshot.ser");
    new SnapshotFile(snapshotFile)
        .save(getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel));
  }

  @Test
  @DisplayName("Lists 11 tools with their arguments, and not table sample")
  public void listTools() {
    final Run run = run("--list-tools");

    assertThat(run.exitCode(), is(0));
    final JsonNode tools = mapper.readTree(run.out()).path("tools");
    final List<String> names = new ArrayList<>();
    for (final JsonNode tool : tools) {
      names.add(tool.path("name").asString());
      assertThat(tool.has("title"), is(true));
      assertThat(tool.has("description"), is(true));
      assertThat(tool.has("inputSchema"), is(true));
    }
    assertThat(names, hasSize(11));
    assertThat(names, not(hasItem("table_sample")));
    assertThat(names, is(names.stream().sorted().toList()));
  }

  @Test
  @DisplayName("Excluded tools are not listed or run")
  @WithSystemProperty(key = "SCHCRWLR_EXCLUDE_TOOLS", value = "lint,list")
  public void excludedTools() {
    final Run listRun = run("--list-tools");
    assertThat(mapper.readTree(listRun.out()).path("tools").size(), is(9));

    assertFailure(run("--snapshot-file", "none.ser", "--tool", "lint"), "Unknown tool <lint>");
  }

  @Test
  @DisplayName("Prints the version")
  public void version() {
    for (final String option : List.of("--version", "-V")) {
      final Run version = run(option);
      assertThat(version.exitCode(), is(0));
      assertThat(version.out().strip(), is(Version.version().toString()));
    }
  }

  @Test
  @DisplayName("No arguments, -h and --help print the same help")
  public void help() {
    final Run help = run("--help");

    assertThat(help.exitCode(), is(0));
    assertThat(help.err(), is(""));
    assertThat(help.out(), containsString("--output-file"));
    assertThat(help.out(), containsString("--tool-arguments"));
    assertThat(run(), is(help));
    assertThat(run("-h"), is(help));
  }

  @Test
  @DisplayName("Help takes priority over invalid options, and writes no file")
  public void helpWithInvalidOptions() {
    final Path outputFile = tempDir.resolve("help.txt");

    for (final Run run :
        List.of(
            run("--no-such-option", "--help", "--output-file", outputFile.toString()),
            run("--list-tools", "--tool", "list", "--help"))) {
      assertThat(run.exitCode(), is(0));
      assertThat(run.out(), containsString("--tool-arguments"));
      assertThat(run.err(), is(""));
    }
    assertThat(Files.exists(outputFile), is(false));
  }

  @Test
  @DisplayName("Option combinations that cannot be used")
  public void badCombinations() {
    final String snapshot = snapshotFile.toString();
    final String listOnly = "--list-tools can be used only with --output-file";

    assertUsageFailure(run("--list-tools", "--tool", "list"), "mutually exclusive");
    assertUsageFailure(run("--snapshot-file", snapshot), "--list-tools");
    assertUsageFailure(run("--list-tools", "--snapshot-file", snapshot), listOnly);
    assertUsageFailure(run("--list-tools", "--tool-arguments", "a.json"), listOnly);
    assertUsageFailure(run("--list-tools", "extra"), "extra");
  }

  @Test
  @DisplayName("Arguments are read from standard input when no file is given")
  public void standardInput() throws IOException {
    final String arguments = "{\"diagram_type\": \"MERMAID\"}";

    final Run run = runWithInput(arguments, "diagram");
    assertThat(run.exitCode(), is(0));
    assertThat(run.out(), containsString("erDiagram"));

    assertThat(runWithInput(" \n", "list"), is(runWithInput("{}", "list")));
    assertFailure(runWithInput("[1]", "list"), "JSON object");
    // A file takes the place of standard input
    final String file = argumentsFile(arguments).toString();
    assertThat(runWithInput("[1]", "diagram", "--tool-arguments", file).exitCode(), is(0));
  }

  @Test
  @DisplayName("UTF-8 and UTF-16 arguments files with a byte order mark")
  public void encodedArguments() throws IOException {
    final String arguments = "\uFEFF{\"diagram_type\": \"MERMAID\"}";

    for (final Charset charset :
        List.of(StandardCharsets.UTF_8, StandardCharsets.UTF_16LE, StandardCharsets.UTF_16BE)) {
      final Path argumentsFile = Files.createTempFile(tempDir, "arguments", ".json");
      Files.write(argumentsFile, arguments.getBytes(charset));

      final Run run = runOnSnapshot("diagram", "--tool-arguments", argumentsFile.toString());

      assertThat(run.err(), run.exitCode(), is(0));
      assertThat(run.out(), containsString("erDiagram"));
    }
  }

  @Test
  @DisplayName("No arguments give the same result as empty arguments")
  public void emptyArguments() throws IOException {
    final Run run = runOnSnapshot("list");

    assertThat(run.exitCode(), is(0));
    assertThat(runOnSnapshot("list", "--tool-arguments", argumentsFile("{}").toString()), is(run));
    assertThat(runOnSnapshot("list", "--tool-arguments="), is(run));
  }

  @Test
  @DisplayName("There is no option for the info level")
  public void noInfoLevelOption() {
    assertUsageFailure(runOnSnapshot("list", "--info-level", "minimum"), "--info-level");
  }

  @Test
  @DisplayName("The info level cannot be lowered")
  @WithSystemProperty(key = "SCHCRWLR_INFO_LEVEL", value = "minimum")
  public void infoLevel() {
    final Run lowered = runOnSnapshot("list");
    System.clearProperty("SCHCRWLR_INFO_LEVEL");

    assertThat(lowered, is(runOnSnapshot("list")));
  }

  @Test
  @DisplayName("The output file holds what standard output would have held")
  public void outputFile() throws IOException {
    final Path listFile = tempDir.resolve("list.json");
    final Path toolsFile = tempDir.resolve("tools.json");

    final Run listRun = runOnSnapshot("list", "--output-file", listFile.toString());
    final Run toolsRun = run("--list-tools", "--output-file", toolsFile.toString());

    assertThat(listRun.exitCode(), is(0));
    assertThat(listRun.out(), is(""));
    assertThat(Files.readString(listFile, StandardCharsets.UTF_8), is(runOnSnapshot("list").out()));
    assertThat(toolsRun.out(), is(""));
    assertThat(Files.readString(toolsFile, StandardCharsets.UTF_8), is(run("--list-tools").out()));
  }

  @Test
  @DisplayName("An existing output file is replaced, but only by a result")
  public void existingOutputFile() throws IOException {
    final Path existingFile = Files.writeString(tempDir.resolve("existing.json"), "keep me");

    assertFailure(
        runOnSnapshot("table_path", "--output-file", existingFile.toString()), "source_table_name");
    assertThat(Files.readString(existingFile), is("keep me"));

    assertThat(runOnSnapshot("list", "--output-file", existingFile.toString()).exitCode(), is(0));
    assertThat(
        Files.readString(existingFile, StandardCharsets.UTF_8), is(runOnSnapshot("list").out()));
  }

  @Test
  @DisplayName("Names that are not ASCII are written as UTF-8")
  public void nonAsciiOutput() throws Exception {
    final String tableName = "BÜCHER_表";
    final Path unicodeSnapshot = tempDir.resolve("unicode.ser");
    try (final Connection connection =
            DriverManager.getConnection("jdbc:hsqldb:mem:scaitools_unicode", "sa", "");
        final Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE \"%s\" (ID INTEGER)".formatted(tableName));
      new SnapshotFile(unicodeSnapshot)
          .save(getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel));
    }
    final Path outputFile = tempDir.resolve("unicode.json");

    final Run run =
        run(
            "--snapshot-file",
            unicodeSnapshot.toString(),
            "--tool",
            "list",
            "--output-file",
            outputFile.toString());

    assertThat(run.err(), run.exitCode(), is(0));
    assertThat(Files.readString(outputFile, StandardCharsets.UTF_8), containsString(tableName));
  }

  @Test
  @DisplayName("A failure with no message is named by its class")
  public void noMessage() {
    assertThat(
        ScaitoolsCommandLine.messageOf(new IllegalStateException()),
        is("java.lang.IllegalStateException"));
  }

  @Test
  @DisplayName("Standard output is one JSON value, with logging on")
  public void jsonResult() {
    final Run run;
    try {
      run = runOnSnapshot("list", "--log-level", "ALL");
    } finally {
      new LoggingConfig(Level.OFF);
    }

    assertThat(run.exitCode(), is(0));
    assertThat(mapper.readTree(run.out()).isObject(), is(true));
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

    assertFailure(run("--tool", "list"), "--command=serialize");
    assertFailure(
        run("--tool", "list", "--snapshot-file", tempDir.resolve("none.ser").toString()),
        "--command=serialize");
    assertFailure(
        run("--tool", "list", "--snapshot-file", damagedFile.toString()), "--command=serialize");
  }

  @Test
  @DisplayName("Damaged and incompatible snapshots give the reason, naming the file once")
  public void snapshotErrors() throws IOException {
    final Path damagedFile = Files.writeString(tempDir.resolve("garbled.ser"), "not a snapshot");
    final Path incompatibleFile = tempDir.resolve("incompatible.ser");
    try (final ObjectOutputStream out =
        new ObjectOutputStream(new GZIPOutputStream(Files.newOutputStream(incompatibleFile)))) {
      out.writeObject("not a catalog");
    }

    assertSnapshotFailure(damagedFile, "is damaged, or is not a snapshot");
    assertSnapshotFailure(incompatibleFile, "Create the snapshot again");
  }

  @Test
  @DisplayName("Running out of stack does not say to create the snapshot again")
  public void smallStack() throws InterruptedException {
    final Path deepFile = tempDir.resolve("deep.ser");
    final Catalog catalog = ScaitoolsHelper.loadCatalog(snapshotFile);
    addDeepAttribute(catalog.getTables().iterator().next());
    saveWithLargeStack(new SnapshotFile(deepFile), catalog);

    final Run run = run("--tool", "list", "--snapshot-file", deepFile.toString());

    assertFailure(run, "-Xss");
    assertThat(run.err(), not(containsString("--command=serialize")));
  }

  @Test
  @DisplayName("Arguments that cannot be used")
  public void badArguments() throws IOException {
    final Path unknownArgument = argumentsFile("{\"no_such_argument\": 1}");

    assertFailure(runOnSnapshot("list", "--tool-arguments", "{}"), "Save the JSON to a file");
    assertFailure(
        runOnSnapshot("list", "--tool-arguments", tempDir.resolve("none.json").toString()),
        "Cannot find or open the arguments file");
    final Path emptyFile = Files.createTempFile(tempDir, "empty", ".json");
    assertFailure(runOnSnapshot("list", "--tool-arguments", emptyFile.toString()), "it is empty");
    assertFailure(
        runOnSnapshot("list", "--tool-arguments", unknownArgument.toString()),
        "database_object_name");
  }

  @Test
  @DisplayName("Unknown and connection-only tools are refused")
  public void refusedTools() {
    assertFailure(runOnSnapshot("no_such_tool"), "Use --list-tools for a full list");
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
  @DisplayName("Logging is off unless a log level is given")
  public void logLevel() {
    final Logger rootLogger = Logger.getLogger("");
    try {
      run("--list-tools", "--log-level", "warning");
      assertThat(rootLogger.getLevel(), is(Level.WARNING));

      run("--list-tools");
      assertThat(rootLogger.getLevel(), is(Level.OFF));
    } finally {
      new LoggingConfig(Level.OFF);
    }
  }

  @Test
  @DisplayName("An unknown option exits with 1")
  public void unknownOption() {
    final Run run = run("--no-such-option");

    assertThat(run.exitCode(), is(1));
    assertThat(run.out(), is(""));
    assertThat(run.err(), startsWith("Unknown option"));
  }

  /** Adds an attribute that is too deep to serialize with a thread stack of the default size. */
  private static void addDeepAttribute(final Table table) {
    List<Object> list = new ArrayList<>();
    for (int i = 0; i < 100_000; i++) {
      final List<Object> outer = new ArrayList<>();
      outer.add(list);
      list = outer;
    }
    table.setAttribute("deep", list);
  }

  private static void saveWithLargeStack(final SnapshotFile snapshotFile, final Catalog catalog)
      throws InterruptedException {
    final AtomicReference<Throwable> failure = new AtomicReference<>();
    final Thread thread =
        new Thread(
            null,
            () -> {
              try {
                snapshotFile.save(catalog);
              } catch (final Throwable e) {
                failure.set(e);
              }
            },
            "large-stack",
            512L * 1024 * 1024);
    thread.start();
    thread.join();
    assertThat(failure.get(), is(nullValue()));
  }

  private Path argumentsFile(final String json) throws IOException {
    return Files.writeString(Files.createTempFile(tempDir, "arguments", ".json"), json);
  }

  private void assertFailure(final Run run, final String message) {
    assertThat(run.exitCode(), is(1));
    assertThat(run.out(), is(""));
    assertThat(run.err(), containsString(message));
  }

  private void assertSnapshotFailure(final Path file, final String reason) {
    final Run run = run("--tool", "list", "--snapshot-file", file.toString());

    assertFailure(run, reason);
    assertThat(run.err(), containsString("--command=serialize"));
    assertThat(run.err().split(Pattern.quote(file.getFileName().toString()), -1).length, is(2));
  }

  private void assertUsageFailure(final Run run, final String message) {
    assertFailure(run, message);
    assertThat(run.err().lines().toList(), hasItem("Run scaitools --help"));
  }

  private Run run(final String... args) {
    return runWithStandardInput("", args);
  }

  private Run runWithStandardInput(final String input, final String... args) {
    final InputStream systemIn = System.in;
    final PrintStream systemOut = System.out;
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final StringWriter err = new StringWriter();
    final int exitCode;
    try {
      System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
      System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
      exitCode = new ScaitoolsCommandLine(new PrintWriter(err)).execute(args);
    } finally {
      System.setIn(systemIn);
      System.setOut(systemOut);
    }
    return new Run(exitCode, out.toString(StandardCharsets.UTF_8), err.toString());
  }

  private Run runOnSnapshot(final String toolName, final String... moreArgs) {
    final List<String> args =
        new ArrayList<>(List.of("--snapshot-file", snapshotFile.toString(), "--tool", toolName));
    args.addAll(List.of(moreArgs));
    return run(args.toArray(new String[0]));
  }

  private Run runWithInput(final String input, final String toolName, final String... moreArgs) {
    final List<String> args =
        new ArrayList<>(List.of("--snapshot-file", snapshotFile.toString(), "--tool", toolName));
    args.addAll(List.of(moreArgs));
    return runWithStandardInput(input, args.toArray(new String[0]));
  }
}
