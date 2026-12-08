/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.test.commandline.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.newCommandLine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.tools.commandline.command.ConnectCommand;
import schemacrawler.tools.commandline.state.ShellState;

@DisableLogging
@DisplayName("Connect command records the connection attempt")
public class ConnectCommandAttemptTest {

  private static final String UNREACHABLE_CONNECTION_URL = "jdbc:hsqldb:hsql://localhost:9/nodb";

  @Test
  @DisplayName("Failed connect with a connection URL leaves the URL and user on the state")
  public void failedConnectWithConnectionUrl() {
    final ShellState state = new ShellState();

    assertThrows(
        RuntimeException.class,
        () ->
            connect(
                state,
                "--url",
                UNREACHABLE_CONNECTION_URL,
                "--user",
                "someuser",
                "--password",
                "pw"));

    assertThat(state.isConnected(), is(false));
    assertThat(state.getConnectionDetails().connectionUrl(), is(UNREACHABLE_CONNECTION_URL));
    assertThat(state.getConnectionDetails().databaseUserName(), is("someuser"));
  }

  @Test
  @DisplayName("Failed connect with a constructed connection URL leaves the URL on the state")
  public void failedConnectWithConstructedConnectionUrl() {
    final ShellState state = new ShellState();

    assertThrows(
        RuntimeException.class,
        () ->
            connect(
                state,
                "--server",
                "test-db",
                "--database",
                "some-database",
                "--user",
                "someuser",
                "--password",
                "pw"));

    assertThat(state.getConnectionDetails().connectionUrl(), is("jdbc:test-db:some-database"));
    assertThat(state.getConnectionDetails().databaseUserName(), is("someuser"));
  }

  @Test
  @DisplayName("Unknown server leaves the connection URL unset")
  public void unknownServer() {
    final ShellState state = new ShellState();

    assertThrows(
        RuntimeException.class,
        () -> connect(state, "--server", "no-such-server", "--user", "someuser"));

    assertThat(state.getConnectionDetails().connectionUrl(), is(emptyString()));
  }

  @Test
  @DisplayName("A second connect attempt does not retain values from the first")
  public void secondAttemptClearsFirst() {
    final ShellState state = new ShellState();
    assertThrows(
        RuntimeException.class,
        () -> connect(state, "--url", UNREACHABLE_CONNECTION_URL, "--user", "firstuser"));

    assertThrows(
        RuntimeException.class,
        () -> connect(state, "--server", "no-such-server", "--user", "seconduser"));

    assertThat(state.getConnectionDetails().connectionUrl(), is(emptyString()));
    assertThat(state.getConnectionDetails().databaseUserName(), is(emptyString()));
  }

  private void connect(final ShellState state, final String... args) {
    final ConnectCommand command = new ConnectCommand(state);
    newCommandLine(command, null).parseArgs(args);
    command.run();
  }
}
