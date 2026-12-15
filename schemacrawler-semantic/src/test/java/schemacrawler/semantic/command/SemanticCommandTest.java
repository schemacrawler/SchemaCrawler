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
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.ExecutableTestUtility.executableOf;
import static schemacrawler.test.ExecutableTestUtility.newOutputOptions;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.OutputOptionsBuilder;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@EnabledOnJava21
@WithTestDatabase
public class SemanticCommandTest {

  private static Catalog crawl(final DatabaseConnectionSource connectionSource) {
    return getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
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
  public void outputEncodingOtherThanUtf8IsRejectedAndWritesNothing(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir) {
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

  @Test
  public void titleIsFromTheSchemaCrawlerOptions(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Path output = tempDir.resolve("shapes.ttl");
    final SemanticCommand command = new SemanticCommand();
    command.setCatalog(crawl(connectionSource));
    command.setSchemaCrawlerOptions(
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel.withTitle("Shop database"));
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
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir) {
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
