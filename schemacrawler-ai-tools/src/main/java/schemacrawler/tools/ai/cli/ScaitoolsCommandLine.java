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

import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import picocli.CommandLine;
import picocli.CommandLine.ParameterException;
import schemacrawler.CommandLineExecutor;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.tools.ai.tools.ExceptionFunctionReturn;
import schemacrawler.tools.ai.tools.FunctionCallback;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionDefinitionRegistry;
import schemacrawler.tools.ai.tools.FunctionParameters;
import schemacrawler.tools.ai.tools.FunctionReturn;
import schemacrawler.tools.offline.jdbc.OfflineConnectionUtility;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;
import us.fatehi.utility.logging.LoggingConfig;

/** Lists the SchemaCrawler AI tools, or runs one of them on a snapshot. */
public final class ScaitoolsCommandLine implements CommandLineExecutor {

  private static final Logger LOGGER = Logger.getLogger(ScaitoolsCommandLine.class.getName());

  /** The message of a failure, or its kind if it has no message. */
  static String messageOf(final Exception exception) {
    final String message = exception.getMessage();
    if (isBlank(message)) {
      return exception.getClass().getName();
    }
    return message;
  }

  private final PrintWriter err;

  /**
   * The result is written to standard output, and tool arguments are read from standard input.
   *
   * @param err Where messages are written
   */
  public ScaitoolsCommandLine(final PrintWriter err) {
    this.err = requireNonNull(err, "No error writer provided");
  }

  /**
   * Parses the command line and runs it.
   *
   * @param args Command-line arguments
   * @return Exit code, 0 on success and 1 on failure
   */
  @Override
  public int execute(final String... args) {
    try {
      run(args);
      return 0;
    } catch (final ParameterException e) {
      LOGGER.log(Level.FINE, e.getMessage(), e);
      err.println(messageOf(e));
      err.println("Run scaitools --help");
      return 1;
    } catch (final Exception e) {
      LOGGER.log(Level.FINE, e.getMessage(), e);
      err.println(messageOf(e));
      return 1;
    } finally {
      err.flush();
    }
  }

  /** Tools that can be run on a snapshot, which has no live database connection. */
  private List<FunctionDefinition<?>> availableTools() {
    return FunctionDefinitionRegistry.getFunctionDefinitionRegistry()
        .getFunctionDefinitions()
        .stream()
        .filter(definition -> !definition.requiresConnection())
        .toList();
  }

  private String listTools() {
    final ObjectNode toolList = mapper.createObjectNode();
    final ArrayNode tools = toolList.putArray("tools");
    for (final FunctionDefinition<?> definition : availableTools()) {
      final ObjectNode tool = tools.addObject();
      tool.put("name", definition.getName());
      tool.put("title", definition.getTitle());
      tool.put("description", definition.getDescription());
      tool.set("inputSchema", definition.toJson().get("inputSchema"));
    }
    return toolList.toPrettyString();
  }

  private FunctionDefinition<?> lookupTool(final String toolName) {
    final FunctionDefinition<?> definition =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry()
            .lookupFunctionDefinition(toolName)
            .orElseThrow(
                () ->
                    new ExecutionRuntimeException(
                        "Unknown tool <%s>. Use --list-tools for a full list".formatted(toolName)));
    if (definition.requiresConnection()) {
      throw new ExecutionRuntimeException(
          "Tool <%s> needs a live database connection".formatted(toolName));
    }
    return definition;
  }

  private void run(final String[] args) throws Exception {
    final ScaitoolsOptions options = new ScaitoolsOptions();
    final Optional<CommandLine> parsed = ScaitoolsHelper.parseCommandLine(options, args);
    if (parsed.isEmpty()) {
      return;
    }
    final CommandLine commandLine = parsed.get();
    // Configure once only, since turning logging off removes the log handlers
    new LoggingConfig(options.logLevel.getLevel());

    final boolean listTools = options.action.listTools;
    if (listTools) {
      if (options.snapshotFile != null || options.toolArguments != null) {
        throw new ParameterException(
            commandLine, "--list-tools can be used only with --output-file");
      }
    } else if (options.snapshotFile == null || isBlank(options.snapshotFile.toString())) {
      throw new ExecutionRuntimeException(
          "No snapshot file given with --snapshot-file. " + ScaitoolsHelper.HOW_TO_CREATE_SNAPSHOT);
    }

    // Find mistakes before loading the snapshot, which can take much longer
    final FunctionDefinition<?> definition = listTools ? null : lookupTool(options.action.toolName);

    final String result =
        listTools ? listTools() : runTool(definition, options.snapshotFile, options.toolArguments);
    ScaitoolsHelper.writeResult(result, options.outputFile);
  }

  private <P extends FunctionParameters> String runTool(
      final FunctionDefinition<P> definition, final Path snapshotFile, final String toolArguments)
      throws Exception {
    final JsonNode arguments = ScaitoolsHelper.readArguments(toolArguments);
    // Check before loading the snapshot, although running the tool checks this too
    FunctionCallback.checkRequiredArguments(definition, arguments);
    final Catalog catalog = ScaitoolsHelper.loadCatalog(snapshotFile);
    final ERModel erModel = SchemaCrawlerUtility.buildERModel(catalog);
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();

    final FunctionReturn result;
    // Some tools, such as lint, need a connection source even for a snapshot. This
    // one stands in
    // for a connection, the same way the MCP server does, and cannot reach a
    // database.
    try (final DatabaseConnectionSource connectionSource =
        DatabaseConnectionSources.fromConnection(
            OfflineConnectionUtility.newOfflineConnection(snapshotFile))) {
      result =
          new FunctionCallback<>(definition, catalog, erModel, importanceModel)
              .execute(arguments, connectionSource);
    }
    if (result instanceof final ExceptionFunctionReturn failure) {
      throw failure.exception();
    }
    return String.valueOf(result.get());
  }
}
