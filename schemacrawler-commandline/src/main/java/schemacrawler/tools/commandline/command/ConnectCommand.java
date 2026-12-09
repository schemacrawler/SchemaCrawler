/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.commandline.command;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.schemacrawler.exceptions.DatabaseAccessException;
import schemacrawler.tools.commandline.state.BaseStateHolder;
import schemacrawler.tools.commandline.state.ConnectionDetails;
import schemacrawler.tools.commandline.state.ShellState;
import schemacrawler.tools.commandline.utility.SchemaCrawlerOptionsConfig;
import schemacrawler.tools.commandline.utility.SchemaRetrievalOptionsConfig;
import schemacrawler.tools.databaseconnector.DatabaseConnectionOptions;
import schemacrawler.tools.databaseconnector.DatabaseConnector;
import schemacrawler.tools.databaseconnector.DatabaseConnectorRegistry;
import schemacrawler.tools.databaseconnector.DatabaseServerHostConnectionOptions;
import schemacrawler.tools.options.Config;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.UserCredentials;
import us.fatehi.utility.string.StringFormat;

@Command(
    name = "connect",
    header = "** Connect to the database",
    description = {
      "",
      "For database connections, please read",
      "https://www.schemacrawler.com/database-support.html",
      "first, before running SchemaCrawler",
      ""
    },
    headerHeading = "",
    synopsisHeading = "Shell Command:%n",
    customSynopsis = {"connect"},
    optionListHeading = "Options:%n",
    footer = {
      "",
      "For additional options, specific to individual database server plugins,",
      "run SchemaCrawler with: `-h servers`",
    })
public class ConnectCommand extends BaseStateHolder implements Runnable {

  private static final Logger LOGGER = Logger.getLogger(ConnectCommand.class.getName());

  @ArgGroup(exclusive = true)
  private DatabaseConnectionGroupOptions databaseConnectionGroupOptions;

  @Spec private Model.CommandSpec spec;
  @Mixin private UserCredentialsOptions userCredentialsOptions;

  private Consumer<ConnectionDetails> connectionDetailsHook;

  public ConnectCommand(final ShellState state) {
    super(state);
  }

  public DatabaseConnectionOptions getDatabaseConnectionOptions() {
    if (databaseConnectionGroupOptions == null) {
      throw new ParameterException(spec.commandLine(), "No database connection options provided");
    }

    final DatabaseConnectionOptions databaseConnectionOptions =
        databaseConnectionGroupOptions.getDatabaseConnectionOptions();
    if (databaseConnectionOptions == null) {
      throw new ParameterException(spec.commandLine(), "No database connection options provided");
    }

    return databaseConnectionOptions;
  }

  @Override
  public void run() {

    try {
      // Match the database connector in the best possible way, using the
      // server argument, or the JDBC connection URL
      final DatabaseConnectionOptions connectionOptions = getDatabaseConnectionOptions();
      requireNonNull(connectionOptions, "No database connection options provided");

      final String databaseSystemIdentifier = connectionOptions.databaseSystemIdentifier();
      final DatabaseConnectorRegistry databaseConnectorRegistry =
          DatabaseConnectorRegistry.getRegistry();
      if (connectionOptions instanceof DatabaseServerHostConnectionOptions
          && !databaseConnectorRegistry.hasDatabaseSystemIdentifier(databaseSystemIdentifier)) {
        throw new ConfigurationException("Unknown server <%s>".formatted(databaseSystemIdentifier));
      }
      final DatabaseConnector databaseConnector =
          databaseConnectorRegistry.getDatabaseConnector(databaseSystemIdentifier);

      LOGGER.log(
          Level.INFO,
          new StringFormat(
              "Using database plugin <%s>", databaseConnector.getDatabaseServerType()));

      loadSchemaCrawlerOptionsBuilder(databaseConnector);
      final UserCredentials userCredentials = getUserCredentials();
      reportConnectionDetails(databaseConnector, connectionOptions, userCredentials);
      createDataSource(databaseConnector, connectionOptions, userCredentials);
      loadSchemaRetrievalOptionsBuilder(databaseConnector);

    } catch (final SQLException e) {
      throw new DatabaseAccessException("Cannot connect to database", e);
    }
  }

  /**
   * Sets a hook that receives the connection URL and user name just before the connection is
   * attempted. Without a hook, nothing is captured.
   */
  public void setConnectionDetailsHook(final Consumer<ConnectionDetails> connectionDetailsHook) {
    this.connectionDetailsHook = connectionDetailsHook;
  }

  private void createDataSource(
      final DatabaseConnector databaseConnector,
      final DatabaseConnectionOptions connectionOptions,
      final UserCredentials userCredentials) {
    requireNonNull(databaseConnector, "No database plugin provided");
    requireNonNull(connectionOptions, "No database connection options provided");
    requireNonNull(userCredentials, "No database connection user credentials provided");

    LOGGER.log(Level.FINE, "Creating data-source");

    // Connect using connection options provided from the command-line,
    // provided configuration, and database plugin defaults
    final DatabaseConnectionSource connectionSource =
        databaseConnector.newDatabaseConnectionSource(connectionOptions, userCredentials);

    state.setConnectionSource(connectionSource);
  }

  private UserCredentials getUserCredentials() {

    if (userCredentialsOptions == null) {
      throw new ParameterException(
          spec.commandLine(), "No database connection credentials provided");
    }
    final UserCredentials userCredentials = userCredentialsOptions.getUserCredentials();
    return userCredentials;
  }

  private void loadSchemaCrawlerOptionsBuilder(final DatabaseConnector databaseConnector) {
    LOGGER.log(Level.FINE, "Creating SchemaCrawler options builder");

    SchemaCrawlerOptions schemaCrawlerOptions =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();
    // Set defaults from database plugin, such as default schema excludes
    schemaCrawlerOptions = databaseConnector.withSchemaCrawlerOptionsDefaults(schemaCrawlerOptions);
    // Override with options from config file
    final Config config = state.getConfig();
    schemaCrawlerOptions = SchemaCrawlerOptionsConfig.fromConfig(schemaCrawlerOptions, config);

    state.setSchemaCrawlerOptions(schemaCrawlerOptions);
  }

  private void loadSchemaRetrievalOptionsBuilder(final DatabaseConnector databaseConnector)
      throws SQLException {
    requireNonNull(databaseConnector, "No database connection options provided");

    LOGGER.log(Level.FINE, "Creating SchemaCrawler retrieval options builder");

    final Config config = state.getConfig();
    try (final Connection connection = state.getConnectionSource().get(); ) {
      final SchemaRetrievalOptionsBuilder schemaRetrievalOptionsBuilder =
          databaseConnector.getSchemaRetrievalOptionsBuilder(connection);
      state.setSchemaRetrievalOptions(
          SchemaRetrievalOptionsConfig.fromConfig(schemaRetrievalOptionsBuilder, config)
              .toOptions());
    }
  }

  private void reportConnectionDetails(
      final DatabaseConnector databaseConnector,
      final DatabaseConnectionOptions connectionOptions,
      final UserCredentials userCredentials) {
    if (connectionDetailsHook == null) {
      // Nobody asked for the details, so they are not captured
      return;
    }
    String connectionUrl;
    try {
      connectionUrl = databaseConnector.getConnectionUrl(connectionOptions);
    } catch (final RuntimeException e) {
      LOGGER.log(Level.FINE, "Could not construct connection URL", e);
      connectionUrl = null;
    }
    // Only the user name is copied, and the password is never passed on
    connectionDetailsHook.accept(new ConnectionDetails(connectionUrl, userCredentials.user()));
  }
}
