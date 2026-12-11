/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.util.function.IntSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.shacl.command.options.ShaclOptions;
import schemacrawler.shacl.render.ShaclWriter;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommand;
import us.fatehi.utility.property.PropertyName;
import us.fatehi.utility.string.StringFormat;

/**
 * The {@code shacl} command. It needs Java 21 or later because Jena does, and it checks that before
 * any class that uses Jena loads, so that the module does no harm on a Java 17 runtime.
 */
public final class ShaclCommand extends AbstractSchemaCrawlerCommand<ShaclOptions> {

  private static final Logger LOGGER = Logger.getLogger(ShaclCommand.class.getName());

  static final int MINIMUM_JAVA_VERSION = 21;

  static final PropertyName COMMAND =
      new PropertyName("shacl", "Generate a SHACL shapes graph for the database schema");

  private final IntSupplier javaVersion;

  /** Creates the command, which checks the version of the running Java. */
  public ShaclCommand() {
    this(() -> Runtime.version().feature());
  }

  /**
   * Creates the command with a given Java version, for tests.
   *
   * @param javaVersion Supplies the feature number of the Java version, such as 17 or 21
   */
  ShaclCommand(final IntSupplier javaVersion) {
    super(COMMAND);
    this.javaVersion = javaVersion;
  }

  /** {@inheritDoc} */
  @Override
  public void execute() {
    checkJavaVersion();
    checkCatalog();

    final String outputFormat = getOutputOptions().getOutputFormatValue();
    final ShaclOutputFormat format = ShaclOutputFormat.fromFormatOrNull(outputFormat);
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

    final ShaclOptions options = getCommandOptions();
    final String title = getSchemaCrawlerOptions().title();

    // Everything is rendered before the output is opened, so a failure writes
    // nothing
    final byte[] shapes = new ShaclWriter(options, title).write(getCatalog(), format);
    try (final PrintWriter out = getOutputOptions().openNewOutputWriter()) {
      out.write(new String(shapes, UTF_8));
    }

    LOGGER.log(Level.INFO, new StringFormat("Generated SHACL shapes in <%s> format", format));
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
