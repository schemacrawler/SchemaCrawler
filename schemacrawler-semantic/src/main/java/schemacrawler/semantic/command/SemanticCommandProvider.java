/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static schemacrawler.semantic.command.SemanticCommand.COMMAND;
import static schemacrawler.tools.executable.commandline.PluginCommand.newPluginCommand;
import static us.fatehi.utility.Utility.isBlank;

import org.jspecify.annotations.Nullable;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.command.options.SemanticOptions;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommandProvider;
import schemacrawler.tools.executable.commandline.PluginCommand;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.OutputOptions;

/**
 * Registers the {@code rdf} command. It holds no Jena type, so the command is discovered, listed
 * and described on a Java 17 runtime.
 */
public final class SemanticCommandProvider extends AbstractSchemaCrawlerCommandProvider {

  /** Creates the provider, supporting only the {@code rdf} command. */
  public SemanticCommandProvider() {
    super(COMMAND);
  }

  /** {@inheritDoc} */
  @Override
  public PluginCommand getCommandLineCommand() {
    final PluginCommand pluginCommand =
        newPluginCommand(
            COMMAND,
            () -> new String[] {"For more information, see https://www.schemacrawler.com/rdf.html"},
            () ->
                new String[] {
                  "RDF is written in one of the formats %s, and the default is turtle."
                      .formatted(String.join(", ", RdfOutputFormat.supportedFormats())),
                  "File extensions are accepted as aliases: %s."
                      .formatted(String.join(", ", RdfOutputFormat.aliases()))
                });
    pluginCommand.addOption(
        "base-iri",
        String.class,
        "Base IRI of the table, column and reference IRIs, which must match the IRIs of the "
            + "data; the default is "
            + SemanticOptionsBuilder.DEFAULT_BASE_IRI);
    // The command line splits the value at commas, and lists the facets as
    // candidates
    pluginCommand.addOption(
        "facets",
        SemanticFacet[].class,
        "Comma-separated facets to write; the default is all of them, and they are always "
            + "written in the same order: concepts, shapes");
    pluginCommand.addOption(
        "database-scope",
        String.class,
        """
        Scope of the urn:dbcatalog identifiers, which says which database they belong to: \
        domain/name, such as example.com/books, or a lower-case UUID; the default is *, \
        which keeps them local and gives a warning\
        """);
    return pluginCommand;
  }

  /** {@inheritDoc} */
  @Override
  public PluginCommand getHelpCommand() {
    final PluginCommand pluginCommand = getCommandLineCommand();
    pluginCommand.addOption(
        "output-format",
        RdfOutputFormat.class,
        "Supported RDF formats",
        "<output-format> is one of ${COMPLETION-CANDIDATES}",
        "Optional");
    return pluginCommand;
  }

  /** {@inheritDoc} */
  @Override
  public SemanticCommand newCommand(final String command, final @Nullable Config config) {
    if (!supportsCommand(command)) {
      throw new ExecutionRuntimeException("Unsupported command <%s>".formatted(command));
    }
    final SemanticOptions options = SemanticOptionsBuilder.builder().fromConfig(config).toOptions();
    final SemanticCommand rdfCommand = new SemanticCommand();
    rdfCommand.configure(options);
    return rdfCommand;
  }

  /** {@inheritDoc} */
  @Override
  public boolean supportsOutputFormat(
      final String command, final @Nullable OutputOptions outputOptions) {
    if (outputOptions == null) {
      return false;
    }
    final String format = outputOptions.getOutputFormatValue();
    return isBlank(format) || RdfOutputFormat.isSupportedFormat(format);
  }
}
