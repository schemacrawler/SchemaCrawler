/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.commandline;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.newCommandLine;
import static us.fatehi.utility.Utility.isBlank;

import java.util.Map;
import java.util.ServiceConfigurationError;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import picocli.CommandLine;
import schemacrawler.CommandLineExecutor;
import schemacrawler.schemacrawler.Version;
import schemacrawler.tools.commandline.command.ConnectCommand;
import schemacrawler.tools.commandline.state.ConnectionDetails;
import schemacrawler.tools.commandline.state.ShellState;
import schemacrawler.tools.commandline.state.StateFactory;
import schemacrawler.tools.commandline.utility.CommandLineUtility;

public final class ConnectionTest implements CommandLineExecutor {

  private static final Logger LOGGER = Logger.getLogger(ConnectionTest.class.getName());

  /**
   * Returns a zero exit code on successful termination. Non-zero otherwise.
   *
   * @param args Command-line arguments
   * @return System exit code
   */
  @Override
  public int execute(final String... args) {

    final ShellState state = new ShellState();
    try {
      requireNonNull(args, "No arguments provided");

      System.out.printf("%s%n%n", Version.about());
      System.out.printf(
          """
          >  The following may contain credentials or sensitive information.
          >  Review before sharing.
          %n
          """);

      state.setDeferCatalogLoad(true);
      final StateFactory stateFactory = new StateFactory(state);

      final ConnectionTestCommands commands = new ConnectionTestCommands();
      final CommandLine commandLine = newCommandLine(commands, stateFactory);
      commandLine.parseArgs(args);

      CommandLineUtility.printEnvironment(state);

      // The connection URL and user name are held here only, until they are printed
      final AtomicReference<ConnectionDetails> connectionDetails =
          new AtomicReference<>(ConnectionDetails.NONE);
      Throwable throwable = null;
      try {
        executeCommandLine(commandLine, connectionDetails::set);
      } catch (final Exception | ServiceConfigurationError | LinkageError e) {
        // Catch errors for missing third-party jars;
        // other errors (e.g. OutOfMemoryError) are intentionally not caught here
        throwable = e;
      }
      final boolean connectionSucceeded = throwable == null;
      System.out.printf("%n");
      System.out.println(
          CommandLineUtility.getDiagnosticConnectionInfo(state, connectionDetails.get()));
      if (!connectionSucceeded) {
        final String message =
            isBlank(throwable.getMessage()) ? throwable.toString() : throwable.getMessage();
        System.out.println("  Connection failed: " + message);
        LOGGER.log(Level.CONFIG, throwable.getMessage(), throwable);
      }
      System.out.flush();

      return connectionSucceeded ? 0 : 1;
    } finally {
      state.close();
    }
  }

  private void executeCommandLine(
      final CommandLine commandLine, final Consumer<ConnectionDetails> connectionDetailsHook) {
    final Map<String, Object> subcommands = commandLine.getMixins();
    final ConnectCommand command = (ConnectCommand) subcommands.get("connect");
    command.setConnectionDetailsHook(connectionDetailsHook);
    LOGGER.log(Level.INFO, "Running command " + command.getClass().getSimpleName());
    command.run();
  }
}
