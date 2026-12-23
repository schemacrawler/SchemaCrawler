/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.addPluginHelpCommands;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.newCommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;
import picocli.CommandLine.Help;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.tools.command.CommandRegistry;
import schemacrawler.tools.command.SchemaCrawlerCommandProvider;
import schemacrawler.tools.commandline.SchemaCrawlerShellCommands;
import schemacrawler.tools.commandline.state.ShellState;
import schemacrawler.tools.commandline.state.StateFactory;
import schemacrawler.tools.executable.commandline.PluginCommand;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptions;
import schemacrawler.tools.options.OutputOptionsBuilder;
import us.fatehi.utility.property.PropertyName;

/**
 * Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. It shows
 * that discovery, the option, the output formats and the command list all work without Jena.
 */
public class SemanticCommandProviderTest {

  private static OutputOptions format(final String value) {
    return OutputOptionsBuilder.builder().withOutputFormatValue(value).toOptions();
  }

  private static List<String> optionNames(final PluginCommand pluginCommand) {
    final List<String> names = new ArrayList<>();
    for (final Object option : (Iterable<?>) pluginCommand) {
      try {
        names.add((String) option.getClass().getMethod("getName").invoke(option));
      } catch (final ReflectiveOperationException e) {
        throw new RuntimeException(e);
      }
    }
    return names;
  }

  private final SemanticCommandProvider provider = new SemanticCommandProvider();

  @Test
  public void baseIriOptionAppearsInTheCommandAndHelp() {
    assertThat(optionNames(provider.getCommandLineCommand()), hasItem("base-iri"));
    assertThat(optionNames(provider.getHelpCommand()), hasItem("base-iri"));
    // The output format and the title are global options
    assertThat(optionNames(provider.getCommandLineCommand()).contains("output-format"), is(false));
    assertThat(optionNames(provider.getCommandLineCommand()).contains("title"), is(false));
  }

  @Test
  public void databaseScopeOptionAppearsInTheCommandAndHelp() {
    assertThat(optionNames(provider.getCommandLineCommand()), hasItem("database-scope"));
    assertThat(optionNames(provider.getHelpCommand()), hasItem("database-scope"));
  }

  @Test
  public void discoveredThroughTheServiceLoader() {
    boolean found = false;
    for (final SchemaCrawlerCommandProvider found1 :
        ServiceLoader.load(SchemaCrawlerCommandProvider.class)) {
      found = found || found1 instanceof SemanticCommandProvider;
    }
    assertThat(found, is(true));
  }

  @Test
  public void facetsOptionAppearsInTheCommandAndHelpAndNamesTheFacets() {
    assertThat(optionNames(provider.getCommandLineCommand()), hasItem("facets"));
    assertThat(optionNames(provider.getHelpCommand()), hasItem("facets"));
    final Config config = ConfigUtility.newConfig();
    config.put("facets", "shapes,vocabulary");
    final ConfigurationException e =
        assertThrows(ConfigurationException.class, () -> provider.newCommand("rdf", config));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
  }

  @Test
  public void helpListsTheAvailableFacets() {
    final CommandLine parent =
        newCommandLine(new SchemaCrawlerShellCommands(), new StateFactory(new ShellState()));
    addPluginHelpCommands(parent, () -> List.of(provider.getHelpCommand()));
    final StringWriter output = new StringWriter();
    parent.getSubcommands().get("command:rdf").usage(new PrintWriter(output), Help.Ansi.OFF);
    final String help = output.toString();
    assertThat(help, containsString("concepts"));
    assertThat(help, containsString("shapes"));
    assertThat(help, not(containsString("header")));
  }

  @Test
  public void helpListsTheFormatsAndTheDefault() {
    final String help = String.join("\n", provider.getCommandLineCommand().getHelpFooter().get());
    for (final String format : RdfOutputFormat.supportedFormats()) {
      assertThat(help, containsString(format));
    }
    assertThat(help, containsString("default is turtle"));
    assertThat(help, containsString("ttl=turtle"));
  }

  @Test
  public void listedInTheCommandRegistry() {
    final List<String> names = new ArrayList<>();
    for (final PropertyName command : CommandRegistry.getRegistry().getRegisteredPlugins()) {
      names.add(command.getName());
    }
    assertThat(names, hasItem("rdf"));
  }

  @Test
  public void newCommandRejectsAnInvalidBaseIri() {
    final Config config = ConfigUtility.newConfig();
    config.put("base-iri", "not an iri");
    assertThrows(ConfigurationException.class, () -> provider.newCommand("rdf", config));
    assertThat(SemanticOptionsBuilder.DEFAULT_BASE_IRI, containsString("example.org"));
  }

  @Test
  public void newCommandUsesTheConfig() {
    assertThat(
        provider.newCommand("rdf", ConfigUtility.newConfig()), instanceOf(SemanticCommand.class));
    assertThrows(
        ExecutionRuntimeException.class,
        () -> provider.newCommand("scribe", ConfigUtility.newConfig()));
  }

  @Test
  public void rejectsMissingOutputOptions() {
    assertThat(provider.supportsOutputFormat("rdf", null), is(false));
  }

  @ParameterizedTest
  @ValueSource(strings = {"shaclc", "trix", "rdfthrift", "rdfproto", "okf", "html", "json"})
  public void rejectsOtherFormats(final String value) {
    assertThat(provider.supportsOutputFormat("rdf", format(value)), is(false));
  }

  @Test
  public void supportsOnlyTheSemanticCommand() {
    assertThat(provider.supportsSchemaCrawlerCommand("rdf", null, null, null), is(true));
    assertThat(provider.supportsSchemaCrawlerCommand("RDF", null, null, null), is(true));
    assertThat(provider.supportsSchemaCrawlerCommand("scribe", null, null, null), is(false));
    assertThat(provider.supportsSchemaCrawlerCommand("shacl", null, null, null), is(false));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "turtle",
        "NTRIPLES",
        "rdfxml",
        "JsonLd",
        "rdfjson",
        "trig",
        "nquads",
        "text",
        "ttl",
        "NT",
        "rdf"
      })
  public void supportsTheFormats(final String value) {
    assertThat(provider.supportsOutputFormat("rdf", format(value)), is(true));
  }
}
