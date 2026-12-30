/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import java.nio.file.Path;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import schemacrawler.tools.commandline.command.LogLevel;

/** Command-line options and help text of {@code scaitools}. */
@Command(
    name = "scaitools",
    description = "Runs a SchemaCrawler AI tool on a snapshot. Never connects to a database.%n",
    sortOptions = false,
    usageHelpWidth = 80,
    footerHeading = "%nExamples:%n",
    footer = {
      "  scaitools --list-tools --output-file tools.json",
      "  scaitools --snapshot-file shop.ser --tool describe_tables \\",
      "    --tool-arguments orders-arguments.json --output-file orders.json",
      "",
      "Exit code is 0 on success. On failure it is 1, with the reason on standard",
      "error."
    })
final class ScaitoolsOptions {

  static final class Action {
    @Option(
        names = "--list-tools",
        order = 1,
        required = true,
        description = "List the tools and their arguments, as JSON")
    boolean listTools;

    @Option(
        names = "--tool",
        order = 2,
        required = true,
        paramLabel = "<name>",
        description = "Tool to run. Needs --snapshot-file")
    String toolName;
  }

  @ArgGroup(exclusive = true, multiplicity = "1")
  Action action;

  @Option(
      names = "--snapshot-file",
      order = 3,
      paramLabel = "<file>",
      description = {
        "Snapshot to run the tool on. Create one with:",
            "schemacrawler --url=<jdbc-url> --user=<user> \\",
        "  --password=<password> --info-level=maximum \\",
            "  --command=serialize --output-format=ser \\",
        "  --output-file=snapshot.ser"
      })
  Path snapshotFile;

  @Option(
      names = "--tool-arguments",
      order = 4,
      paramLabel = "<file>",
      description = {
        "JSON file with the arguments for the tool. Without this option, they are read from"
            + " standard input, and empty input means no arguments.",
        "Agents and scripts should always give this option, or the command may seem to be hung"
            + " waiting on input.",
        "Put arguments in a file: JSON on the command line needs escaping that differs between"
            + " shells.",
        "Example: {\"table_name\": \".*\\.ORDERS\"}"
      })
  String toolArguments;

  @Option(
      names = "--output-file",
      order = 5,
      paramLabel = "<file>",
      description = {
        "Write the result to a file. Agents and scripts should always use this: results can be"
            + " large, and a file is complete and always UTF-8."
      })
  Path outputFile;

  @Option(
      names = "--log-level",
      order = 6,
      paramLabel = "<level>",
      description = {
        "Write log messages to standard error, at one of ${COMPLETION-CANDIDATES}.",
        "Defaults to OFF."
      })
  LogLevel logLevel = LogLevel.OFF;

  @Option(
      names = {"-h", "--help"},
      order = 7,
      usageHelp = true,
      description = "Show this help")
  boolean helpRequested;

  @Option(
      names = {"-V", "--version"},
      order = 8,
      versionHelp = true,
      description = "Show the version")
  boolean versionRequested;
}
