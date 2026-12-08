/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.commandline.state;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schemacrawler.CrawlOptions;
import schemacrawler.schemacrawler.FilterOptions;
import schemacrawler.schemacrawler.GrepOptions;
import schemacrawler.schemacrawler.LimitOptions;
import schemacrawler.schemacrawler.LoadOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.state.AbstractExecutionState;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.string.StringFormat;

public class ShellState extends AbstractExecutionState implements AutoCloseable {

  private static final Logger LOGGER = Logger.getLogger(ShellState.class.getName());

  private Config baseConfig;
  private Config commandOptions;
  private Config catalogLoaderOptions;
  private Throwable lastException;
  private ConnectionDetails connectionDetails = ConnectionDetails.NONE;

  private SchemaCrawlerOptions schemaCrawlerOptions;
  private CrawlOptions loadedCrawlOptions;
  private SchemaRetrievalOptions schemaRetrievalOptions;
  private boolean isDeferCatalogLoad;

  public void clearConnectionDetails() {
    connectionDetails = ConnectionDetails.NONE;
  }

  @Override
  public void close() {
    sweep();
  }

  public void disconnect() {
    final DatabaseConnectionSource connectionSource = getConnectionSource();
    if (connectionSource == null) {
      return;
    }
    try {
      connectionSource.close();
      LOGGER.log(Level.INFO, new StringFormat("Closing database connections"));
    } catch (final Exception e) {
      LOGGER.log(Level.WARNING, "Cannot close database connections");
    }
    clearConnectionSource();
  }

  public Config getConfig() {
    final Config config = ConfigUtility.newConfig();
    config.merge(baseConfig);
    config.merge(commandOptions);
    config.merge(catalogLoaderOptions);

    return config;
  }

  public ConnectionDetails getConnectionDetails() {
    return connectionDetails;
  }

  public Throwable getLastException() {
    return lastException;
  }

  public SchemaCrawlerOptions getSchemaCrawlerOptions() {
    return schemaCrawlerOptions;
  }

  public SchemaRetrievalOptions getSchemaRetrievalOptions() {
    return schemaRetrievalOptions;
  }

  public boolean isCatalogStale() {
    return hasCatalog()
        && loadedCrawlOptions != null
        && (schemaCrawlerOptions == null
            || !loadedCrawlOptions.equals(schemaCrawlerOptions.crawlOptions()));
  }

  public boolean isConnected() {
    return hasConnectionSource();
  }

  public boolean isDeferCatalogLoad() {
    return isDeferCatalogLoad;
  }

  public boolean isLoaded() {
    return hasCatalog() && !isCatalogStale();
  }

  public void markCatalogLoaded() {
    if (!hasCatalog()) {
      throw new IllegalStateException("No catalog is loaded");
    }
    if (schemaCrawlerOptions == null) {
      throw new IllegalStateException("No SchemaCrawler options are available");
    }
    loadedCrawlOptions = schemaCrawlerOptions.crawlOptions();
  }

  public void setBaseConfig(final Config baseConfig) {
    if (baseConfig != null) {
      this.baseConfig = baseConfig;
    } else {
      this.baseConfig = ConfigUtility.newConfig();
    }
  }

  public void setCatalogLoaderOptions(final Map<String, Object> catalogLoaderOptions) {
    if (catalogLoaderOptions != null) {
      this.catalogLoaderOptions = ConfigUtility.fromMap(catalogLoaderOptions);
    } else {
      this.catalogLoaderOptions = null;
    }
  }

  public void setCommandOptions(final Map<String, Object> commandOptions) {
    if (commandOptions != null) {
      this.commandOptions = ConfigUtility.fromMap(commandOptions);
    } else {
      this.commandOptions = null;
    }
  }

  /** Records the details of a connection attempt, which are kept even if the attempt fails. */
  public void setConnectionDetails(final ConnectionDetails connectionDetails) {
    this.connectionDetails = connectionDetails == null ? ConnectionDetails.NONE : connectionDetails;
  }

  public void setDeferCatalogLoad(final boolean isDeferCatalogLoad) {
    this.isDeferCatalogLoad = isDeferCatalogLoad;
  }

  public void setLastException(final Throwable lastException) {
    this.lastException = lastException;
  }

  public void setSchemaCrawlerOptions(final SchemaCrawlerOptions schemaCrawlerOptions) {
    this.schemaCrawlerOptions = schemaCrawlerOptions;
  }

  public void setSchemaRetrievalOptions(final SchemaRetrievalOptions schemaRetrievalOptions) {
    this.schemaRetrievalOptions = schemaRetrievalOptions;
  }

  public void sweep() {
    disconnect();
    super.clear();
    baseConfig = null;
    commandOptions = null;
    schemaCrawlerOptions = null;
    loadedCrawlOptions = null;
    schemaRetrievalOptions = null;
    lastException = null;
    clearConnectionDetails();
  }

  /** Update SchemaCrawler options by reassignment. */
  public void withFilterOptions(final FilterOptions filterOptions) {
    schemaCrawlerOptions = schemaCrawlerOptions.withFilterOptions(filterOptions);
  }

  /** Update SchemaCrawler options by reassignment. */
  public void withGrepOptions(final GrepOptions grepOptions) {
    schemaCrawlerOptions = schemaCrawlerOptions.withGrepOptions(grepOptions);
  }

  /** Update SchemaCrawler options by reassignment. */
  public void withLimitOptions(final LimitOptions limitOptions) {
    schemaCrawlerOptions = schemaCrawlerOptions.withLimitOptions(limitOptions);
  }

  /** Update SchemaCrawler options by reassignment. */
  public void withLoadOptions(final LoadOptions loadOptions) {
    schemaCrawlerOptions = schemaCrawlerOptions.withLoadOptions(loadOptions);
  }

  /** Update SchemaCrawler options by reassignment. */
  public void withTitle(final String title) {
    schemaCrawlerOptions = schemaCrawlerOptions.withTitle(title);
  }
}
