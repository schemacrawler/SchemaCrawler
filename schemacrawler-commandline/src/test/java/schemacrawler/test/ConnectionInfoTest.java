/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.newCommandLine;
import static us.fatehi.test.utility.extensions.FileHasContent.contentsOf;

import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.commandline.command.ConnectCommand;
import schemacrawler.tools.commandline.state.ConnectionDetails;
import schemacrawler.tools.commandline.state.ShellState;
import schemacrawler.tools.commandline.utility.CommandLineLogger;
import schemacrawler.tools.commandline.utility.CommandLineUtility;
import us.fatehi.test.utility.extensions.CaptureSystemStreams;
import us.fatehi.test.utility.extensions.CapturedSystemStreams;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
@CaptureSystemStreams
@DisplayName("Connection information formatting")
public class ConnectionInfoTest {

  private static final String UNREACHABLE_CONNECTION_URL = "jdbc:hsqldb:hsql://localhost:9/nodb";
  private static final ConnectionDetails DETAILS =
      new ConnectionDetails("jdbc:test-db:some-database", "someuser");

  @Test
  @DisplayName("Diagnostics, connected: connection URL, user, product, driver in order")
  public void diagnosticsConnected(final DatabaseConnectionSource connectionSource) {
    final ShellState state = new ShellState();
    state.setConnectionSource(connectionSource);

    final String info = CommandLineUtility.getDiagnosticConnectionInfo(state, DETAILS);

    assertThat(info, startsWith("Connection:"));
    final int connectionUrl = info.indexOf("JDBC URL:");
    final int user = info.indexOf("Database user:");
    final int product = info.indexOf("Database Product:");
    final int driver = info.indexOf("JDBC Driver:");
    assertThat("Connection URL is listed", connectionUrl > 0, is(true));
    assertThat("User follows connection URL", user > connectionUrl, is(true));
    assertThat("Product follows user", product > user, is(true));
    assertThat("Driver follows product", driver > product, is(true));
  }

  @Test
  @DisplayName("Diagnostics, failed with a connection URL: connection URL and user only")
  public void diagnosticsFailedWithConnectionUrl() {
    final ShellState state = new ShellState();

    final String info = CommandLineUtility.getDiagnosticConnectionInfo(state, DETAILS);

    assertThat(info, containsString("JDBC URL: jdbc:test-db:some-database"));
    assertThat(info, containsString("Database user: someuser"));
    assertThat(info, not(containsString("Database Product:")));
    assertThat(info, not(containsString("JDBC Driver:")));
    assertThat(info, not(containsString("Not connected")));
  }

  @Test
  @DisplayName("Diagnostics, failed without a connection URL: no connection URL line")
  public void diagnosticsFailedWithoutConnectionUrl() {
    final ShellState state = new ShellState();

    final String info =
        CommandLineUtility.getDiagnosticConnectionInfo(
            state, new ConnectionDetails(null, "someuser"));

    assertThat(info, not(containsString("JDBC URL:")));
    assertThat(info, containsString("Database user: someuser"));
    assertThat(info, not(containsString("Database Product:")));
  }

  @Test
  @DisplayName("Diagnostics, nothing attempted: not connected")
  public void diagnosticsNothingAttempted() {
    final String info =
        CommandLineUtility.getDiagnosticConnectionInfo(new ShellState(), ConnectionDetails.NONE);

    assertThat(info, containsString("Not connected to a database"));
  }

  @Test
  @DisplayName("Plain form lists product and driver only")
  public void plainConnected(final DatabaseConnectionSource connectionSource) {
    final ShellState state = new ShellState();
    state.setConnectionSource(connectionSource);

    final String info = CommandLineUtility.getConnectionInfo(state);

    assertThat(info, containsString("Database Product:"));
    assertThat(info, containsString("JDBC Driver:"));
    assertThat(info, not(containsString("JDBC URL:")));
    assertThat(info, not(containsString("Database user:")));
    assertThat(info, not(containsString("Database:")));
  }

  @Test
  @DisplayName("Plain form after a failed connect omits connection URL and user")
  public void plainAfterFailedConnect() {
    final ShellState state = failedConnect();

    final String info = CommandLineUtility.getConnectionInfo(state);

    assertThat(info, containsString("Not connected to a database"));
    assertThat(info, not(containsString(UNREACHABLE_CONNECTION_URL)));
    assertThat(info, not(containsString("someuser")));
  }

  @Test
  @DisplayName("Error output lists product and driver, not connection URL or user")
  public void errorOutput(
      final DatabaseConnectionSource connectionSource, final CapturedSystemStreams streams) {
    final ShellState state = new ShellState();
    state.setConnectionSource(connectionSource);

    CommandLineUtility.printCommandLineErrorMessage("some error", state);

    final String err = contentsOf(streams.err());
    assertThat(err, containsString("Database Product:"));
    assertThat(err, containsString("JDBC Driver:"));
    assertThat(err, not(containsString("JDBC URL:")));
    assertThat(err, not(containsString("Database user:")));
  }

  @Test
  @DisplayName("Error output after a failed connect omits connection URL and user")
  public void errorOutputAfterFailedConnect(final CapturedSystemStreams streams) {
    final ShellState state = failedConnect();

    CommandLineUtility.printCommandLineErrorMessage("some error", state);

    final String err = contentsOf(streams.err());
    assertThat(err, not(containsString(UNREACHABLE_CONNECTION_URL)));
    assertThat(err, not(containsString("someuser")));
  }

  @Test
  @DisplayName("INFO log lists product and driver, not connection URL or user")
  public void infoLog(final DatabaseConnectionSource connectionSource) {
    final ShellState state = new ShellState();
    state.setConnectionSource(connectionSource);

    final StringBuilder logged = new StringBuilder();
    final Logger logger = Logger.getAnonymousLogger();
    logger.setUseParentHandlers(false);
    logger.setLevel(Level.INFO);
    logger.addHandler(
        new Handler() {
          @Override
          public void close() {}

          @Override
          public void flush() {}

          @Override
          public void publish(final LogRecord record) {
            logged.append(record.getMessage()).append('\n');
          }
        });

    new CommandLineLogger(logger).logState(state);

    assertThat(logged.toString(), containsString("Database Product:"));
    assertThat(logged.toString(), containsString("JDBC Driver:"));
    assertThat(logged.toString(), not(containsString("JDBC URL:")));
    assertThat(logged.toString(), not(containsString("Database user:")));
    assertThat(logged.toString(), not(containsString("someuser")));
  }

  /** Runs a connect without a hook that fails, as the interactive shell would. */
  private ShellState failedConnect() {
    final ShellState state = new ShellState();
    final ConnectCommand command = new ConnectCommand(state);
    newCommandLine(command, null)
        .parseArgs("--url", UNREACHABLE_CONNECTION_URL, "--user", "someuser", "--password", "pw");
    assertThrows(RuntimeException.class, command::run);
    return state;
  }
}
