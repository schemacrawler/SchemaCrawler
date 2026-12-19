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
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.ExecutableTestUtility.executableOf;
import static schemacrawler.test.ExecutableTestUtility.newOutputOptions;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptionsBuilder;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@EnabledOnJava21
@WithTestDatabase
public class SemanticCommandTest {

  private static Catalog crawl(final DatabaseConnectionSource connectionSource) throws Exception {
    return crawl(connectionSource, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
  }

  private static Catalog crawl(
      final DatabaseConnectionSource connectionSource, final SchemaCrawlerOptions options)
      throws Exception {
    try (final Connection connection = connectionSource.get()) {
      return getCatalog(connection, options);
    }
  }

  private static String write(
      final DatabaseConnectionSource connectionSource, final Path tempDir, final String facets)
      throws Exception {
    final Path output = tempDir.resolve("out.ttl");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(output)
            .withOutputFormatValue("turtle")
            .toOptions());
    final Config config =
        facets == null
            ? ConfigUtility.newConfig()
            : ConfigUtility.fromMap(Map.of("facets", facets));
    command.configure(SemanticOptionsBuilder.builder().fromConfig(config).toOptions());
    command.execute();
    return Files.readString(output, StandardCharsets.UTF_8);
  }

  @Test
  public void anUnknownFacetFailsBeforeAnyOutput(@TempDir final Path tempDir) {
    final Config config = ConfigUtility.fromMap(Map.of("facets", "shapes,vocabulary"));
    final ConfigurationException e =
        assertThrows(
            ConfigurationException.class,
            () -> SemanticOptionsBuilder.builder().fromConfig(config));
    assertThat(e.getMessage(), containsString("vocabulary"));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
    assertThat(Files.exists(tempDir.resolve("out.ttl")), is(false));
  }

  @Test
  public void defaultFacetsWriteTheConceptsTheCatalogNodeAndTheShapes(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final String turtle = write(connectionSource, tempDir, null);
    assertThat(turtle.indexOf("skos:ConceptScheme"), greaterThan(-1));
    assertThat(turtle.indexOf("owl:Ontology"), greaterThan(turtle.indexOf("skos:ConceptScheme")));
    assertThat(turtle, containsString("skos:ConceptScheme"));
    assertThat(turtle, containsString("sh:NodeShape"));
  }

  @Test
  public void executableRejectsAnUnsupportedFormatBeforeWritingAnything(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir) {
    for (final String format : new String[] {"shaclc", "trix", "rdfthrift", "rdfproto"}) {
      final Path output = tempDir.resolve("shapes-" + format);
      final SchemaCrawlerExecutable executable = executableOf("rdf");
      executable.setOutputOptions(newOutputOptions(format, output));
      executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
      executable.setConnectionSource(connectionSource);

      final ExecutionRuntimeException e =
          assertThrows(ExecutionRuntimeException.class, executable::execute);
      assertThat(e.getMessage(), containsString("not supported"));
      assertThat(Files.exists(output), is(false));
    }
  }

  @Test
  public void facetNamesIgnoreCase(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    assertThat(write(connectionSource, tempDir, "Concepts"), containsString("skos:ConceptScheme"));
  }

  @Test
  public void formatIsTakenFromTheFileExtension(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.nt");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    // No output format value, so it is derived from the file extension, which is an
    // alias
    command.setOutputOptions(OutputOptionsBuilder.builder().withOutputFile(output).toOptions());
    command.configure(SemanticOptionsBuilder.builder().toOptions());
    command.execute();

    final Model model = ModelFactory.createDefaultModel();
    RDFDataMgr.read(model, Files.newInputStream(output), Lang.NTRIPLES);
    assertThat(model.isEmpty(), is(false));
  }

  @Test
  public void onlyTheConcepts(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final String turtle = write(connectionSource, tempDir, "concepts");
    assertThat(turtle, containsString("skos:ConceptScheme"));
    assertThat(turtle, not(containsString("owl:Ontology")));
    assertThat(turtle, not(containsString("dcat:Catalog")));
    assertThat(turtle, not(containsString("sh:NodeShape")));
  }

  @Test
  public void onlyTheShapes(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final String turtle = write(connectionSource, tempDir, "shapes");
    assertThat(turtle, containsString("sh:NodeShape"));
    assertThat(turtle, not(containsString("skos:ConceptScheme")));
    assertThat(turtle, containsString("owl:Ontology"));
  }

  @Test
  public void outputEncodingOtherThanUtf8IsRejectedAndWritesNothing(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.ttl");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(output)
            // toOptions() copies the input encoding to the output encoding
            .withInputEncoding(StandardCharsets.ISO_8859_1)
            .withOutputEncoding(StandardCharsets.ISO_8859_1)
            .toOptions());
    command.configure(SemanticOptionsBuilder.builder().toOptions());

    final ExecutionRuntimeException e =
        assertThrows(ExecutionRuntimeException.class, command::execute);
    assertThat(e.getMessage(), containsString("ISO-8859-1"));
    assertThat(Files.exists(output), is(false));
  }

  @ParameterizedTest
  @ValueSource(strings = {"header", "object-types"})
  public void retiredFacetsFailBeforeAnyOutput(
      final String facet,
      final DatabaseConnectionSource connectionSource,
      @TempDir final Path tempDir) {
    final ConfigurationException e =
        assertThrows(ConfigurationException.class, () -> write(connectionSource, tempDir, facet));
    assertThat(e.getMessage(), containsString(facet));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
    assertThat(Files.exists(tempDir.resolve("out.ttl")), is(false));
  }

  @Test
  public void theOrderOfTheOptionDoesNotMatter(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final String turtle = write(connectionSource, tempDir, "shapes,concepts");
    assertThat(turtle.indexOf("owl:Ontology"), greaterThan(-1));
    assertThat(turtle.indexOf("skos:ConceptScheme"), greaterThan(-1));
    assertThat(turtle.indexOf("owl:Ontology"), greaterThan(turtle.indexOf("skos:ConceptScheme")));
    assertThat(turtle.indexOf("sh:NodeShape"), greaterThan(turtle.indexOf("owl:Ontology")));
  }

  @Test
  public void titleIsFromTheCrawlInfoOfTheCatalog(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.ttl");
    final SchemaCrawlerOptions options =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withTitle("Shop database");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource, options));
    command.setSchemaCrawlerOptions(options);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(output)
            .withOutputFormatValue("turtle")
            .toOptions());
    command.configure(SemanticOptionsBuilder.builder().toOptions());
    command.execute();

    assertThat(Files.readString(output, StandardCharsets.UTF_8), containsString("Shop database"));
  }

  @Test
  public void unsupportedFormatWritesNothing(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.out");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(output)
            .withOutputFormatValue("rdfthrift")
            .toOptions());
    command.configure(SemanticOptionsBuilder.builder().toOptions());

    final ExecutionRuntimeException e =
        assertThrows(ExecutionRuntimeException.class, command::execute);
    assertThat(e.getMessage(), containsString("rdfthrift"));
    assertThat(Files.exists(output), is(false));
  }

  @Test
  public void writesTurtleForALoadedCatalog(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.ttl");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(output)
            .withOutputFormatValue("turtle")
            .toOptions());
    command.configure(
        SemanticOptionsBuilder.builder().withBaseIri("https://data.example.com/shop").toOptions());
    command.execute();

    final Model model = ModelFactory.createDefaultModel();
    RDFDataMgr.read(model, Files.newInputStream(output), Lang.TURTLE);
    assertThat(model.isEmpty(), is(false));
    assertThat(
        model.containsResource(model.getResource("https://data.example.com/shop/")), is(true));
  }
}
