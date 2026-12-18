/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.function.IntSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.command.options.SemanticOptions;
import schemacrawler.semantic.render.RdfWriter;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommand;
import us.fatehi.utility.property.PropertyName;
import us.fatehi.utility.string.StringFormat;

/**
 * The {@code rdf} command. It needs Java 21 or later because Jena does, and it checks that before
 * any class that uses Jena loads, so that the module does no harm on a Java 17 runtime.
 */
public final class SemanticCommand extends AbstractSchemaCrawlerCommand<SemanticOptions> {

  private static final Logger LOGGER = Logger.getLogger(SemanticCommand.class.getName());

  static final int MINIMUM_JAVA_VERSION = 21;

  static final PropertyName COMMAND =
      new PropertyName(
          "rdf",
          "Generate RDF for the database schema: SKOS concepts and SHACL shapes, with the catalog"
              + " node of the database");

  private final IntSupplier javaVersion;

  /** Creates the command, which checks the version of the running Java. */
  SemanticCommand() {
    this(() -> Runtime.version().feature());
  }

  /**
   * Creates the command with a given Java version, for tests.
   *
   * @param javaVersion Supplies the feature number of the Java version, such as 17 or 21
   */
  SemanticCommand(final IntSupplier javaVersion) {
    super(COMMAND);
    this.javaVersion = javaVersion;
  }

  /** {@inheritDoc} */
  @Override
  public void execute() {
    checkJavaVersion();
    checkCatalog();

    final String outputFormat = getOutputOptions().getOutputFormatValue();
    final RdfOutputFormat format = RdfOutputFormat.fromFormatOrNull(outputFormat);
    if (format == null) {
      throw new ExecutionRuntimeException(
          "Output format <%s> not supported for command <%s>".formatted(outputFormat, command));
    }

    final Charset outputCharset = getOutputOptions().getOutputCharset();
    if (!UTF_8.equals(outputCharset)) {
      throw new ExecutionRuntimeException(
          "The <%s> command writes RDF in UTF-8, so output encoding <%s> is not supported"
              .formatted(COMMAND.getName(), outputCharset));
    }

    final SemanticOptions options = getCommandOptions();
    final String title = getSchemaCrawlerOptions().title();

    // Everything is rendered before the output is opened, so a failure writes
    // nothing
    final byte[] shapes = new RdfWriter(options, title).write(getCatalog(), format);
    try (final PrintWriter out = getOutputOptions().openNewOutputWriter()) {
      out.write(new String(shapes, UTF_8));
    }

    LOGGER.log(Level.INFO, new StringFormat("Generated RDF in <%s> format", format));
  }

  /** {@inheritDoc} */
  @Override
  public boolean usesConnection() {
    return false;
  }

  private void checkJavaVersion() {
    final int found = javaVersion.getAsInt();
    if (found < MINIMUM_JAVA_VERSION) {
      throw new ExecutionRuntimeException(
          "The <%s> command needs Java %d or later, but found Java %d"
              .formatted(COMMAND.getName(), MINIMUM_JAVA_VERSION, found));
    }
  }
}
