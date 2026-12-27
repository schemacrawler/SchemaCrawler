/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.linter;

import static java.util.Objects.requireNonNull;
import static schemacrawler.utility.TableRowCountsUtility.getRowCount;
import static schemacrawler.utility.TableRowCountsUtility.hasRowCount;

import java.io.Serial;
import java.sql.Connection;
import schemacrawler.filter.NamedObjectFilters;
import schemacrawler.schema.SimpleTableType;
import schemacrawler.schema.Table;
import schemacrawler.tools.lint.BaseLinter;
import schemacrawler.tools.lint.BaseLinterProvider;
import schemacrawler.tools.lint.LintCollector;
import schemacrawler.tools.lint.LintSeverity;
import schemacrawler.tools.lint.Linter;
import us.fatehi.utility.property.PropertyName;

public class LinterProviderTableEmpty extends BaseLinterProvider {

  @Serial private static final long serialVersionUID = -7901644028908017034L;

  public LinterProviderTableEmpty() {
    super(LinterTableEmpty.class.getName());
  }

  @Override
  public Linter newLinter(final LintCollector lintCollector) {
    return new LinterTableEmpty(getPropertyName(), lintCollector);
  }
}

class LinterTableEmpty extends BaseLinter {

  private boolean isMissingRowCounts;

  public LinterTableEmpty(final PropertyName propertyName, final LintCollector lintCollector) {
    super(propertyName, lintCollector);
    setSeverity(LintSeverity.low);
    setTableTypesFilter(NamedObjectFilters.tableTypes(SimpleTableType.table));
  }

  @Override
  public String getSummary() {
    return "empty table";
  }

  @Override
  protected void start(final Connection connection) {
    isMissingRowCounts = false;
  }

  @Override
  protected void lint(final Table table, final Connection connection) {
    requireNonNull(table, "No table provided");

    if (!hasRowCount(table)) {
      isMissingRowCounts = true;
    } else if (getRowCount(table) == 0) {
      addTableLint(table, getSummary());
    }
  }

  @Override
  protected void end(final Connection connection) {
    if (isMissingRowCounts) {
      addFailureLint("check failed, row counts are not loaded");
    }
  }
}
