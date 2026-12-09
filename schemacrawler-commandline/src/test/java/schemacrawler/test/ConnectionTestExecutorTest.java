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
import static us.fatehi.test.utility.extensions.FileHasContent.contentsOf;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.test.utility.DisableLogging;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.commandline.ConnectionTest;
import us.fatehi.test.utility.DatabaseConnectionInfo;
import us.fatehi.test.utility.extensions.CaptureSystemStreams;
import us.fatehi.test.utility.extensions.CapturedSystemStreams;

@WithTestDatabase
@CaptureSystemStreams
@DisableLogging
@DisplayName("Connection-test command-line executor")
public class ConnectionTestExecutorTest {

  private static final String PASSWORD = "synthetic-secret-password";
  private static final String UNREACHABLE_CONNECTION_URL = "jdbc:hsqldb:hsql://localhost:9/nodb";

  @Test
  @DisplayName("Returns success and reports the connection URL")
  public void connectionTest(
      final DatabaseConnectionInfo connectionInfo, final CapturedSystemStreams streams) {
    final int exitCode =
        new ConnectionTest()
            .execute("--url", connectionInfo.connectionUrl(), "--user", "sa", "--password", "");

    assertThat(exitCode, is(0));
    assertThat(contentsOf(streams.out()), containsString(connectionInfo.connectionUrl()));
  }

  @Test
  @DisplayName("Reports connection URL, user, product and driver in order")
  public void connectionTestOrder(
      final DatabaseConnectionInfo connectionInfo, final CapturedSystemStreams streams) {
    new ConnectionTest()
        .execute("--url", connectionInfo.connectionUrl(), "--user", "sa", "--password", "");

    final String out = contentsOf(streams.out());
    final int connectionUrl = out.indexOf("JDBC URL:");
    final int user = out.indexOf("Database user:");
    final int product = out.indexOf("Database Product:");
    final int driver = out.indexOf("JDBC Driver:");
    assertThat(connectionUrl > 0, is(true));
    assertThat(user > connectionUrl, is(true));
    assertThat(product > user, is(true));
    assertThat(driver > product, is(true));
  }

  @Test
  @DisplayName("Failure with a provided connection URL reports URL, user and message, not password")
  public void failureWithConnectionUrl(final CapturedSystemStreams streams) {
    final int exitCode =
        new ConnectionTest()
            .execute(
                "--url", UNREACHABLE_CONNECTION_URL, "--user", "someuser", "--password", PASSWORD);

    final String out = contentsOf(streams.out());
    assertThat(exitCode, is(1));
    assertThat(out, containsString("JDBC URL: " + UNREACHABLE_CONNECTION_URL));
    assertThat(out, containsString("Database user: someuser"));
    assertThat(out, containsString("Connection failed:"));
    assertThat(out, not(containsString("Database Product:")));
    assertThat(out, not(containsString("JDBC Driver:")));
    assertThat(out, not(containsString(PASSWORD)));
    assertThat(
        "Warning precedes the connection URL",
        out.indexOf("Review before sharing") < out.indexOf("JDBC URL:"),
        is(true));
  }

  @Test
  @DisplayName("Failure with a constructed connection URL reports URL, user and message")
  public void failureWithConstructedConnectionUrl(final CapturedSystemStreams streams) {
    final int exitCode =
        new ConnectionTest()
            .execute(
                "--server",
                "test-bundle-db",
                "--database",
                "some-database",
                "--user",
                "someuser",
                "--password",
                PASSWORD);

    final String out = contentsOf(streams.out());
    assertThat(exitCode, is(1));
    assertThat(out, containsString("JDBC URL: jdbc:test-bundle-db:some-database"));
    assertThat(out, containsString("Database user: someuser"));
    assertThat(out, not(containsString(PASSWORD)));
  }

  @Test
  @DisplayName("Unknown server reports a failure and no connection URL")
  public void failureUnknownServer(final CapturedSystemStreams streams) {
    final int exitCode =
        new ConnectionTest().execute("--server", "no-such-server", "--user", "someuser");

    final String out = contentsOf(streams.out());
    assertThat(exitCode, is(1));
    assertThat(out, containsString("Connection failed:"));
    assertThat(out, not(containsString("JDBC URL:")));
  }
}
