/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.test.commandline.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.newCommandLine;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.commandline.command.ConnectCommand;
import schemacrawler.tools.commandline.state.ConnectionDetails;
import schemacrawler.tools.commandline.state.ShellState;
import us.fatehi.test.utility.DatabaseConnectionInfo;

@WithTestDatabase
@DisableLogging
@DisplayName("Connect command reports connection details only when asked")
public class ConnectCommandAttemptTest {

  private static final String UNREACHABLE_CONNECTION_URL = "jdbc:hsqldb:hsql://localhost:9/nodb";

  @Test
  @DisplayName("Failed connect with a connection URL reports the URL and user to the hook")
  public void failedConnectWithConnectionUrl() {
    final AtomicReference<ConnectionDetails> reported = new AtomicReference<>();

    assertThrows(
        RuntimeException.class,
        () ->
            connect(
                new ShellState(),
                reported::set,
                "--url",
                UNREACHABLE_CONNECTION_URL,
                "--user",
                "someuser",
                "--password",
                "pw"));

    assertThat(reported.get().connectionUrl(), is(UNREACHABLE_CONNECTION_URL));
    assertThat(reported.get().databaseUserName(), is("someuser"));
  }

  @Test
  @DisplayName("Failed connect with a constructed connection URL reports the URL to the hook")
  public void failedConnectWithConstructedConnectionUrl() {
    final AtomicReference<ConnectionDetails> reported = new AtomicReference<>();

    assertThrows(
        RuntimeException.class,
        () ->
            connect(
                new ShellState(),
                reported::set,
                "--server",
                "test-bundle-db",
                "--database",
                "some-database",
                "--user",
                "someuser",
                "--password",
                "pw"));

    assertThat(reported.get().connectionUrl(), is("jdbc:test-bundle-db:some-database"));
    assertThat(reported.get().databaseUserName(), is("someuser"));
  }

  @Test
  @DisplayName("Unknown server reports nothing to the hook")
  public void unknownServer() {
    final AtomicReference<ConnectionDetails> reported = new AtomicReference<>();

    assertThrows(
        RuntimeException.class,
        () -> connect(new ShellState(), reported::set, "--server", "no-such-server"));

    assertThat(reported.get() == null, is(true));
  }

  @Test
  @DisplayName("Interactive-shell connect keeps no connection details")
  public void connectWithoutHook(final DatabaseConnectionInfo connectionInfo) {
    final ShellState state = new ShellState();

    connect(state, null, "--url", connectionInfo.connectionUrl(), "--user", "sa", "--password", "");

    assertThat(state.isConnected(), is(true));
    state.close();
    assertThat(holdsConnectionDetails(ShellState.class), is(false));
    assertThat(holdsConnectionDetails(ConnectCommand.class), is(false));
  }

  @Test
  @DisplayName("Failed connect without a hook records nothing")
  public void failedConnectWithoutHook() {
    final ShellState state = new ShellState();

    assertThrows(
        RuntimeException.class,
        () ->
            connect(
                state,
                null,
                "--url",
                UNREACHABLE_CONNECTION_URL,
                "--user",
                "someuser",
                "--password",
                "pw"));

    assertThat(state.isConnected(), is(false));
    assertThat(holdsConnectionDetails(ShellState.class), is(false));
    assertThat(holdsConnectionDetails(ConnectCommand.class), is(false));
  }

  private void connect(
      final ShellState state, final Consumer<ConnectionDetails> hook, final String... args) {
    final ConnectCommand command = new ConnectCommand(state);
    command.setConnectionDetailsHook(hook);
    newCommandLine(command, null).parseArgs(args);
    command.run();
  }

  /** Neither the shell state nor the connect command may have a member for the details. */
  private boolean holdsConnectionDetails(final Class<?> type) {
    for (final Field field : type.getDeclaredFields()) {
      if (field.getType() == ConnectionDetails.class) {
        return true;
      }
    }
    return false;
  }
}
