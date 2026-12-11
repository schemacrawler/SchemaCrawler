/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.utility.CommandlineTestUtility.commandlineExecution;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.test.utility.DatabaseConnectionInfo;

@EnabledOnJava21
@WithTestDatabase
public class ShaclCommandLineTest {

  private static Map<String, String> args(final String... keyValues) {
    final Map<String, String> args = new HashMap<>();
    args.put("--info-level", "maximum");
    for (int i = 0; i < keyValues.length; i += 2) {
      args.put(keyValues[i], keyValues[i + 1]);
    }
    return args;
  }

  private static Lang langOf(final ShaclOutputFormat format) {
    return switch (format) {
      case turtle -> Lang.TURTLE;
      case ntriples -> Lang.NTRIPLES;
      case rdfxml -> Lang.RDFXML;
      case jsonld -> Lang.JSONLD;
      case rdfjson -> Lang.RDFJSON;
      case trig -> Lang.TRIG;
      case nquads -> Lang.NQUADS;
    };
  }

  private static Model read(final Path file, final Lang lang) throws Exception {
    final Model model = ModelFactory.createDefaultModel();
    try (final InputStream in = Files.newInputStream(file)) {
      RDFDataMgr.read(model, in, lang);
    }
    return model;
  }

  @Test
  public void baseIriAndTitleAreUsed(final DatabaseConnectionInfo connectionInfo) throws Exception {
    final Path output =
        commandlineExecution(
            connectionInfo,
            "shacl",
            args("--base-iri", "https://data.example.com/shop", "--title", "Shop database"),
            "turtle");

    final String text = Files.readString(output, StandardCharsets.UTF_8);
    assertThat(text, containsString("<https://data.example.com/shop/PUBLIC/BOOKS/AUTHORS>"));
    assertThat(text.contains("https://example.org/db/"), is(false));
    assertThat(text, containsString("Shop database"));
  }

  @Test
  public void defaultBaseIriWithoutATitle(final DatabaseConnectionInfo connectionInfo)
      throws Exception {
    final Path output = commandlineExecution(connectionInfo, "shacl", args(), "turtle");

    final String text = Files.readString(output, StandardCharsets.UTF_8);
    assertThat(text, containsString("<https://example.org/db/PUBLIC/BOOKS/AUTHORS>"));
  }

  @Test
  public void defaultFormatIsTurtle(final DatabaseConnectionInfo connectionInfo) throws Exception {
    final Path output = commandlineExecution(connectionInfo, "shacl", args(), "text");

    final String text = Files.readString(output, StandardCharsets.UTF_8);
    assertThat(text, containsString("PREFIX sh:"));
    final Model model = read(output, Lang.TURTLE);
    assertThat(model.size() > 100, is(true));
  }

  @ParameterizedTest
  @EnumSource(ShaclOutputFormat.class)
  public void everyFormatIsWrittenAndParsesBack(
      final ShaclOutputFormat format, final DatabaseConnectionInfo connectionInfo)
      throws Exception {
    final Path output = commandlineExecution(connectionInfo, "shacl", args(), format.name());

    assertThat(Files.size(output) > 0, is(true));
    final Model model = read(output, langOf(format));
    assertThat(model.size() > 100, is(true));
    assertThat(
        model.containsResource(model.getResource("https://example.org/db/PUBLIC/BOOKS/AUTHORS")),
        is(true));
  }
}
