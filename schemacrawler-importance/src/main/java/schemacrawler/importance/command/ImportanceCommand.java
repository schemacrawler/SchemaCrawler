/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.command;

import java.io.IOException;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.importance.options.ImportanceOptions;
import schemacrawler.importance.options.ImportanceReportOutputFormat;
import schemacrawler.importance.report.ImportanceReport;
import schemacrawler.importance.report.ImportanceReportGenerator;
import schemacrawler.importance.report.ImportanceReportWriter;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommand;
import us.fatehi.utility.property.PropertyName;

/** Generates a topology-based importance report for database tables and views. */
public final class ImportanceCommand extends AbstractSchemaCrawlerCommand<ImportanceOptions> {

  static final PropertyName COMMAND =
      new PropertyName("importance", "Generate a database object importance report");

  public ImportanceCommand() {
    super(COMMAND);
  }

  @Override
  public void execute() {
    checkCatalog();

    final ImportanceReportOutputFormat outputFormat =
        ImportanceReportOutputFormat.fromFormat(getOutputOptions().getOutputFormatValue());
    final ImportanceModelBuilder modelBuilder = ImportanceModelBuilder.builder(getCatalog());
    if (hasERModel()) {
      modelBuilder.withERModel(getERModel());
    }
    final ImportanceModel importanceModel = modelBuilder.build();
    final ImportanceReport report =
        new ImportanceReportGenerator(importanceModel).report(getCommandOptions());
    try {
      ImportanceReportWriter.write(report, outputFormat, getOutputOptions());
    } catch (final IOException e) {
      throw new ExecutionRuntimeException("Could not generate importance report", e);
    }
  }

  @Override
  public boolean usesConnection() {
    return false;
  }
}
