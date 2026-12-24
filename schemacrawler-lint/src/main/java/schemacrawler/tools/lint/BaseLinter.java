/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.lint;

import java.io.Serializable;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.filter.NamedObjectFilter;
import schemacrawler.filter.NamedObjectFilters;
import schemacrawler.inclusionrule.IncludeAll;
import schemacrawler.inclusionrule.InclusionRule;
import schemacrawler.schema.Column;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schema.Table;
import schemacrawler.tools.lint.config.LinterConfig;
import us.fatehi.utility.property.PropertyName;
import us.fatehi.utility.string.StringFormat;

/**
 * Evaluates a catalog and creates lints. This base class has core for visiting a catalog, and
 * creating states.Also contains utility methods for subclasses. Needs to be overridden by custom
 * linters.
 */
public abstract class BaseLinter extends AbstractLinter {

  private static final Logger LOGGER = Logger.getLogger(BaseLinter.class.getName());

  private InclusionRule tableInclusionRule;
  private InclusionRule columnInclusionRule;
  private NamedObjectFilter<Table> tableTypesFilter;

  protected BaseLinter(final PropertyName linterName, final LintCollector lintCollector) {
    super(linterName, lintCollector);
    setTableTypesFilter(null);
    tableInclusionRule = new IncludeAll();
    columnInclusionRule = new IncludeAll();
  }

  @Override
  public final void configure(final LinterConfig linterConfig) {
    super.configure(linterConfig);
    if (linterConfig != null) {
      tableInclusionRule = linterConfig.getTableInclusionRule();
      columnInclusionRule = linterConfig.getColumnInclusionRule();
    }
  }

  @Override
  public final void execute() {
    try (final Connection connection = getConnection(); ) {
      start(connection);
      final Collection<Table> tables = getCatalog().getTables();
      for (final Table table : tables) {
        if (includeTable(table)) {
          lint(table, connection);
        } else {
          LOGGER.log(
              Level.FINE,
              new StringFormat("Excluding table <%s> for lint <%s>", table, getLinterId()));
        }
      }
      end(connection);
    } catch (final Exception e) {
      LOGGER.log(Level.WARNING, e.getMessage(), e);
    }
  }

  protected final void addCatalogLint(final String message) {
    addLint(ConceptualObjectType.catalog, getCatalog(), message, null);
  }

  protected final <V extends Serializable> void addCatalogLint(
      final String message, final V value) {
    addLint(ConceptualObjectType.catalog, getCatalog(), message, value);
  }

  protected final void addTableLint(final Table table, final String message) {
    addLint(ConceptualObjectType.table, table, message, null);
  }

  protected final <V extends Serializable> void addTableLint(
      final Table table, final String message, final V value) {
    addLint(ConceptualObjectType.table, table, message, value);
  }

  protected void end(final Connection connection) {
    // Default implementation - NO-OP
  }

  protected final List<Column> getColumns(final Table table) {
    if (table == null) {
      return List.of();
    }

    final List<Column> columns = new ArrayList<>(table.getColumns());
    for (final Iterator<Column> iterator = columns.iterator(); iterator.hasNext(); ) {
      final Column column = iterator.next();
      if (!includeColumn(column)) {
        iterator.remove();
      }
    }
    return columns;
  }

  /**
   * Allow linters to take appropriate action based on system information such as type of database,
   * JDBC driver, JVM version or operating system.
   *
   * @return SchemaCrawler crawl information.
   */
  protected final CrawlInfo getCrawlInfo() {
    if (!hasCrawlInfo()) {
      return null;
    }
    return getCatalog().getCrawlInfo();
  }

  protected final boolean hasCrawlInfo() {
    return hasCatalog() && getCatalog().getCrawlInfo() != null;
  }

  protected abstract void lint(Table table, Connection connection);

  protected final void setTableTypesFilter(final NamedObjectFilter<Table> tableTypesFilter) {
    if (tableTypesFilter == null) {
      this.tableTypesFilter = table -> true;
    } else {
      this.tableTypesFilter = tableTypesFilter;
    }
  }

  protected void start(final Connection connection) {
    // Default implementation - NO-OP
  }

  private final boolean includeColumn(final Column column) {
    return column != null && NamedObjectFilters.<Column>fullName(columnInclusionRule).test(column);
  }

  private final boolean includeTable(final Table table) {
    return table != null
        && NamedObjectFilters.<Table>fullName(tableInclusionRule).and(tableTypesFilter).test(table);
  }
}
