/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import static schemacrawler.schemacrawler.exceptions.ExceptionUtility.isStackOverflow;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.IOUtility.isFileReadable;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.ioresource.InputResourceUtility.openInputStream;
import static us.fatehi.utility.ioresource.InputResourceUtility.openOutputWriter;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import picocli.CommandLine;
import picocli.CommandLine.Help;
import picocli.CommandLine.ParseResult;
import picocli.CommandLine.UnmatchedArgumentException;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.Version;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.serialization.SnapshotException;
import schemacrawler.serialization.SnapshotFile;
import tools.jackson.databind.JsonNode;

/** Parses the command line, and reads and writes the files and streams, of {@code scaitools}. */
final class ScaitoolsHelper {

  static final String HOW_TO_CREATE_SNAPSHOT =
      """
      Create a snapshot with: schemacrawler --url=<jdbc-url> --user=<user> --password=<password>\
       --info-level=maximum --command=serialize --output-format=ser\
       --output-file=snapshot.ser\
      """;

  static Catalog loadCatalog(final Path snapshotFile) {
    try {
      // Check first, for a clearer message than the one from deserialization
      checkReadableFile(snapshotFile, "snapshot file");
      return new SnapshotFile(snapshotFile).load();
    } catch (final SnapshotException e) {
      // Creating the snapshot again does not help if it needs a larger thread stack
      if (isStackOverflow(e)) {
        throw e;
      }
      // The message already names the file and gives the reason
      throw new ExecutionRuntimeException(
          "%s. %s".formatted(e.getMessage(), HOW_TO_CREATE_SNAPSHOT), e);
    } catch (final Exception e) {
      throw new ExecutionRuntimeException(
          "Cannot read the snapshot file <%s>: %s. %s"
              .formatted(snapshotFile, e.getMessage(), HOW_TO_CREATE_SNAPSHOT),
          e);
    }
  }

  /**
   * Parses the command line, and prints the help or the version to standard output if that is what
   * it asks for. Help takes priority over everything else, even over arguments that cannot be used.
   *
   * @param options Object annotated with the picocli options, which are set from the arguments
   * @param args Command-line arguments
   * @return The parsed command line, or empty if there is nothing more to do
   * @throws Exception If the arguments cannot be used
   */
  static Optional<CommandLine> parseCommandLine(final Object options, final String[] args)
      throws Exception {
    final CommandLine commandLine = new CommandLine(options);
    commandLine.getCommandSpec().version(Version.version().toString());
    // Collect errors instead of throwing them, so that help takes priority over all
    // of them
    commandLine.getCommandSpec().parser().collectErrors(true);
    commandLine.setCaseInsensitiveEnumValuesAllowed(true);
    // Agents read the messages, so keep terminal color codes out of them
    commandLine.setColorScheme(Help.defaultColorScheme(Help.Ansi.OFF));

    if (args.length == 0) {
      try (final PrintWriter out = new PrintWriter(openOutputWriter(null))) {
        commandLine.usage(out);
      }
      return Optional.empty();
    }
    final ParseResult parseResult = commandLine.parseArgs(args);
    if (commandLine.isUsageHelpRequested()) {
      try (final PrintWriter out = new PrintWriter(openOutputWriter(null))) {
        commandLine.usage(out);
      }
      return Optional.empty();
    }
    if (commandLine.isVersionHelpRequested()) {
      try (final PrintWriter out = new PrintWriter(openOutputWriter(null))) {
        commandLine.printVersionHelp(out);
      }
      return Optional.empty();
    }
    final List<Exception> errors = parseResult.errors();
    if (!errors.isEmpty()) {
      // An unknown option says more than the errors that follow from it
      throw errors.stream()
          .filter(UnmatchedArgumentException.class::isInstance)
          .findFirst()
          .orElse(errors.get(0));
    }
    return Optional.of(commandLine);
  }

  /**
   * Reads tool arguments.
   *
   * @param toolArguments A file name, or blank to read standard input, where empty input is no
   *     arguments
   * @return JSON object with the arguments
   */
  static JsonNode readArguments(final String toolArguments) throws IOException {
    final boolean isStandardInput = isBlank(toolArguments);
    final String source;
    if (isStandardInput) {
      source = "arguments on standard input";
    } else {
      final String value = toolArguments.strip();
      if (value.startsWith("{") || value.startsWith("[")) {
        throw new ExecutionRuntimeException(
            "--tool-arguments takes the path of a JSON file, not JSON text."
                + " Save the JSON to a file");
      }
      source = "arguments file <%s>".formatted(toolArguments);
    }

    // No file means standard input
    final Path argumentsFile = isStandardInput ? null : Path.of(toolArguments);
    if (!isStandardInput) {
      checkReadableFile(argumentsFile, "arguments file");
    }
    final JsonNode arguments;
    // Parse bytes, not characters, so that the encoding is detected
    try (final InputStream in = openInputStream(argumentsFile)) {
      arguments = mapper.readTree(in);
    } catch (final Exception e) {
      throw new ExecutionRuntimeException(
          "Cannot read the %s: %s".formatted(source, e.getMessage()), e);
    }
    if (isStandardInput && arguments.isMissingNode()) {
      return mapper.createObjectNode();
    }
    if (!arguments.isObject()) {
      throw new ExecutionRuntimeException("The %s does not hold a JSON object".formatted(source));
    }
    return arguments;
  }

  /**
   * Writes the result to standard output, or to a file.
   *
   * @param result Result of the command
   * @param outputFile File to write or replace, or null for standard output
   */
  static void writeResult(final String result, final Path outputFile) throws IOException {
    try (final BufferedWriter writer = openOutputWriter(outputFile)) {
      writer.write(result);
      writer.newLine();
    } catch (final IOException e) {
      // Do not leave a partly written file behind - attempt to delete it
      if (outputFile != null) {
        Files.deleteIfExists(outputFile);
      }
      throw e;
    }
  }

  private static void checkReadableFile(final Path file, final String description) {
    if (!isFileReadable(file)) {
      throw new ExecutionRuntimeException(
          "Cannot find or open the %s <%s>, or it is empty".formatted(description, file));
    }
  }

  private ScaitoolsHelper() {
    // Prevent instantiation
  }
}
