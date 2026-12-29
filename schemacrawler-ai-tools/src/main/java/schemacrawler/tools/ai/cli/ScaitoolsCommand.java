/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.isBlank;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.logging.Level;
import java.util.logging.Logger;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Help;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.Version;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.tools.ai.tools.ExceptionFunctionReturn;
import schemacrawler.tools.ai.tools.FunctionCallback;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionDefinitionRegistry;
import schemacrawler.tools.ai.tools.FunctionParameters;
import schemacrawler.tools.ai.tools.FunctionReturn;
import schemacrawler.tools.offline.jdbc.OfflineConnectionUtility;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.SerializedCatalogUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import us.fatehi.utility.CollectionsUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;
import us.fatehi.utility.readconfig.ReadConfig;

/** Lists the SchemaCrawler AI tools, or runs one of them on a snapshot. */
@Command(
    name = "scaitools",
    description = {
      "Runs a SchemaCrawler AI tool on a snapshot.",
      "Without --tool, lists the tools with their arguments."
    },
    mixinStandardHelpOptions = true,
    sortOptions = false)
public final class ScaitoolsCommand implements Callable<Integer> {

  private static final Logger LOGGER = Logger.getLogger(ScaitoolsCommand.class.getName());

  private static final String EXCLUDE_TOOLS = "SCHCRWLR_EXCLUDE_TOOLS";

  private static final String HOW_TO_CREATE_SNAPSHOT =
      """
      Create a snapshot with: schemacrawler --url=<jdbc-url> --user=<user> --password=<password>\
       --info-level=maximum --command=serialize --output-format=ser\
       --output-file=snapshot.ser\
      """;

  /**
   * Parses the command line and runs it.
   *
   * @param out Where the result is written
   * @param err Where messages are written
   * @param env Environment variables
   * @param args Command-line arguments
   * @return Exit code, 0 on success and 1 on failure
   */
  public static int execute(
      final PrintWriter out, final PrintWriter err, final ReadConfig env, final String... args) {
    final CommandLine commandLine = new CommandLine(new ScaitoolsCommand(env));
    commandLine.getCommandSpec().version(Version.version().toString());
    commandLine.getCommandSpec().exitCodeOnInvalidInput(1);
    commandLine.getCommandSpec().exitCodeOnExecutionException(1);
    commandLine.setOut(out);
    commandLine.setErr(err);
    // Agents read the messages, so keep terminal color codes out of them
    commandLine.setColorScheme(Help.defaultColorScheme(Help.Ansi.OFF));
    commandLine.setExecutionExceptionHandler(
        (exception, cmd, parseResult) -> {
          LOGGER.log(Level.FINE, exception.getMessage(), exception);
          cmd.getErr().println(exception.getMessage());
          return 1;
        });
    final int exitCode = commandLine.execute(args);
    out.flush();
    err.flush();
    return exitCode;
  }

  private final ReadConfig env;

  @Spec private CommandSpec spec;

  @Option(
      names = "--snapshot-file",
      paramLabel = "<path>",
      description = "Snapshot file to run the tool on")
  private String snapshotFile;

  @Option(names = "--tool", paramLabel = "<name>", description = "Tool to run")
  private String toolName;

  @Option(
      names = "--tool-arguments",
      paramLabel = "<file>",
      description = "JSON file with the arguments for the tool")
  private String toolArguments;

  private ScaitoolsCommand(final ReadConfig env) {
    this.env = requireNonNull(env, "No environment accessor provided");
  }

  @Override
  public Integer call() throws Exception {
    if (toolName == null) {
      listTools();
      return 0;
    }
    return runTool(lookupTool());
  }

  /** Tools that can be run on a snapshot, in order of name. */
  private List<FunctionDefinition<?>> availableTools() {
    final Set<String> excludedTools = excludedTools();
    return FunctionDefinitionRegistry.getFunctionDefinitionRegistry()
        .getFunctionDefinitions()
        .stream()
        .filter(definition -> !definition.requiresConnection())
        .filter(definition -> !excludedTools.contains(definition.getName()))
        .sorted(Comparator.<FunctionDefinition<?>, String>comparing(FunctionDefinition::getName))
        .toList();
  }

  /** The server rejects a call without a required argument, so this does too. */
  private void checkRequiredArguments(
      final FunctionDefinition<?> definition, final JsonNode arguments) {
    final List<String> missingNames = new ArrayList<>();
    for (final JsonNode required : definition.toJson().path("inputSchema").path("required")) {
      if (!arguments.hasNonNull(required.asString())) {
        missingNames.add(required.asString());
      }
    }
    if (!missingNames.isEmpty()) {
      throw new ExecutionRuntimeException(
          "Tool <%s> needs these arguments in the --tool-arguments file: %s"
              .formatted(definition.getName(), String.join(", ", missingNames)));
    }
  }

  private Set<String> excludedTools() {
    return Set.of(CollectionsUtility.splitList(env.getStringValue(EXCLUDE_TOOLS, "")));
  }

  private void listTools() {
    final ArrayNode tools = mapper.createArrayNode();
    for (final FunctionDefinition<?> definition : availableTools()) {
      final ObjectNode tool = tools.addObject();
      tool.put("name", definition.getName());
      tool.put("description", definition.getDescription());
      tool.set("inputSchema", definition.toJson().get("inputSchema"));
    }
    spec.commandLine().getOut().println(tools.toPrettyString());
  }

  private Catalog loadCatalog() {
    if (isBlank(snapshotFile)) {
      throw new ExecutionRuntimeException(
          "No snapshot file given with --snapshot-file. " + HOW_TO_CREATE_SNAPSHOT);
    }
    try {
      return SerializedCatalogUtility.deserializeCatalog(
          readableFile(snapshotFile, "snapshot file"));
    } catch (final Exception e) {
      throw new ExecutionRuntimeException(
          "Cannot read the snapshot file <%s>: %s. %s"
              .formatted(snapshotFile, e.getMessage(), HOW_TO_CREATE_SNAPSHOT),
          e);
    }
  }

  private FunctionDefinition<?> lookupTool() {
    final List<FunctionDefinition<?>> availableTools = availableTools();
    for (final FunctionDefinition<?> definition : availableTools) {
      if (definition.getName().equals(toolName)) {
        return definition;
      }
    }

    if (excludedTools().contains(toolName)) {
      throw new ExecutionRuntimeException(
          "Tool <%s> is excluded by %s".formatted(toolName, EXCLUDE_TOOLS));
    }
    final boolean needsConnection =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry().getFunctionDefinitions().stream()
            .anyMatch(definition -> definition.getName().equals(toolName));
    if (needsConnection) {
      throw new ExecutionRuntimeException(
          "Tool <%s> needs a live database connection, which scaitools does not make"
              .formatted(toolName));
    }
    final List<String> validNames =
        availableTools.stream().map(FunctionDefinition::getName).toList();
    throw new ExecutionRuntimeException(
        "Unknown tool <%s>. Valid tools are %s".formatted(toolName, String.join(", ", validNames)));
  }

  private Path readableFile(final String fileName, final String description) {
    try {
      final Path path = Path.of(fileName);
      if (Files.isRegularFile(path) && Files.isReadable(path)) {
        return path;
      }
    } catch (final InvalidPathException e) {
      LOGGER.log(Level.FINE, e.getMessage(), e);
    }
    throw new ExecutionRuntimeException(
        "Cannot find or open the %s <%s>".formatted(description, fileName));
  }

  private JsonNode readArguments() throws IOException {
    if (isBlank(toolArguments)) {
      return mapper.createObjectNode();
    }
    final String value = toolArguments.strip();
    if (value.startsWith("{") || value.startsWith("[")) {
      throw new ExecutionRuntimeException(
          "--tool-arguments takes the path of a JSON file, not JSON text. Save the JSON to a file");
    }

    final Path argumentsFile = readableFile(toolArguments, "arguments file");
    final JsonNode arguments;
    try {
      arguments = mapper.readTree(Files.readString(argumentsFile));
    } catch (final Exception e) {
      throw new ExecutionRuntimeException(
          "Cannot read the arguments file <%s>: %s".formatted(toolArguments, e.getMessage()), e);
    }
    if (!arguments.isObject()) {
      throw new ExecutionRuntimeException(
          "The arguments file <%s> does not hold a JSON object".formatted(toolArguments));
    }
    return arguments;
  }

  private <P extends FunctionParameters> int runTool(final FunctionDefinition<P> definition)
      throws Exception {
    // Read the arguments first, since loading the snapshot can take much longer
    final JsonNode arguments = readArguments();
    checkRequiredArguments(definition, arguments);
    final Catalog catalog = loadCatalog();
    final ERModel erModel = SchemaCrawlerUtility.buildERModel(catalog);
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();

    final FunctionReturn result;
    // Some tools, such as lint, need a connection source even for a snapshot. This one stands in
    // for a connection, the same way the MCP server does, and cannot reach a database.
    try (final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(
            OfflineConnectionUtility.newOfflineConnection(Path.of(snapshotFile)))) {
      result =
          new FunctionCallback<>(definition, catalog, erModel, importanceModel)
              .execute(arguments, connectionSource);
    }
    if (result instanceof final ExceptionFunctionReturn failure) {
      throw failure.exception();
    }
    spec.commandLine().getOut().println(result.get());
    return 0;
  }
}
