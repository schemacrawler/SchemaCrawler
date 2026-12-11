/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command;

import static schemacrawler.shacl.command.ShaclCommand.COMMAND;
import static schemacrawler.tools.executable.commandline.PluginCommand.newPluginCommand;
import static us.fatehi.utility.Utility.isBlank;

import org.jspecify.annotations.Nullable;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.shacl.command.options.ShaclOptions;
import schemacrawler.shacl.command.options.ShaclOptionsBuilder;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommandProvider;
import schemacrawler.tools.executable.commandline.PluginCommand;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.OutputOptions;

/**
 * Registers the {@code shacl} command. It holds no Jena type, so the command is discovered, listed
 * and described on a Java 17 runtime.
 */
public final class ShaclCommandProvider extends AbstractSchemaCrawlerCommandProvider {

  /** Creates the provider, supporting only the {@code shacl} command. */
  public ShaclCommandProvider() {
    super(COMMAND);
  }

  /** {@inheritDoc} */
  @Override
  public PluginCommand getCommandLineCommand() {
    final PluginCommand pluginCommand =
        newPluginCommand(
            COMMAND,
            () ->
                new String[] {"For more information, see https://www.schemacrawler.com/shacl.html"},
            () ->
                new String[] {
                  "Shapes are written in one of the formats %s, and the default is turtle."
                      .formatted(String.join(", ", ShaclOutputFormat.supportedFormats())),
                  "File extensions are accepted as aliases: %s."
                      .formatted(String.join(", ", ShaclOutputFormat.aliases()))
                });
    pluginCommand.addOption(
        "base-iri",
        String.class,
        "Base IRI of the table, column and reference IRIs, which must match the IRIs of the "
            + "data; the default is "
            + ShaclOptionsBuilder.DEFAULT_BASE_IRI);
    return pluginCommand;
  }

  /** {@inheritDoc} */
  @Override
  public PluginCommand getHelpCommand() {
    final PluginCommand pluginCommand = getCommandLineCommand();
    pluginCommand.addOption(
        "output-format",
        ShaclOutputFormat.class,
        "Supported shapes formats",
        "<output-format> is one of ${COMPLETION-CANDIDATES}",
        "Optional");
    return pluginCommand;
  }

  /** {@inheritDoc} */
  @Override
  public ShaclCommand newCommand(final String command, final @Nullable Config config) {
    if (!supportsCommand(command)) {
      throw new ExecutionRuntimeException("Unsupported command <%s>".formatted(command));
    }
    final ShaclOptions options = ShaclOptionsBuilder.builder().fromConfig(config).toOptions();
    final ShaclCommand shaclCommand = new ShaclCommand();
    shaclCommand.configure(options);
    return shaclCommand;
  }

  /** {@inheritDoc} */
  @Override
  public boolean supportsOutputFormat(
      final String command, final @Nullable OutputOptions outputOptions) {
    if (outputOptions == null) {
      return false;
    }
    final String format = outputOptions.getOutputFormatValue();
    return isBlank(format) || ShaclOutputFormat.isSupportedFormat(format);
  }
}
