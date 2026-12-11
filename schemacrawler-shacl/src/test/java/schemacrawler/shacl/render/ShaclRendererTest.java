/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.render;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.apache.jena.query.Dataset;
import org.apache.jena.query.DatasetFactory;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.riot.RDFLanguages;
import org.apache.jena.riot.RDFWriterRegistry;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.shacl.command.ShaclOutputFormat;

@EnabledOnJava21
public class ShaclRendererTest {

  private static final String EX = "https://example.org/db/";

  private static int indexOf(final byte[] data, final byte[] pattern) {
    for (int i = 0; i <= data.length - pattern.length; i++) {
      int j = 0;
      while (j < pattern.length && data[i + j] == pattern[j]) {
        j++;
      }
      if (j == pattern.length) {
        return i;
      }
    }
    return -1;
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

  private static Model validModel() {
    final Model model = ModelFactory.createDefaultModel();
    model.setNsPrefix("sh", SHACLM.NS);
    final Resource shape = model.createResource(EX + "PUBLIC/BÜCHER");
    shape.addProperty(RDF.type, SHACLM.NodeShape);
    final Resource property = model.createResource(EX + "PUBLIC/BÜCHER#TITEL");
    property.addProperty(RDF.type, SHACLM.PropertyShape);
    property.addProperty(SHACLM.path, property);
    property.addProperty(SHACLM.name, "Ünïcödé – 名前");
    property.addLiteral(SHACLM.maxCount, model.createTypedLiteral(1));
    shape.addProperty(SHACLM.property, property);
    return model;
  }

  private final ShaclRenderer renderer = new ShaclRenderer();

  @ParameterizedTest
  @EnumSource(
      value = ShaclOutputFormat.class,
      names = {"trig", "nquads"})
  public void datasetFormatsUseTheDefaultGraph(final ShaclOutputFormat format) {
    final Model model = validModel();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    renderer.render(model, format, out);

    final Dataset dataset = DatasetFactory.create();
    RDFDataMgr.read(dataset, new ByteArrayInputStream(out.toByteArray()), langOf(format));
    assertThat(dataset.getDefaultModel().isIsomorphicWith(model), is(true));
    assertThat(dataset.listNames().hasNext(), is(false));
  }

  @ParameterizedTest
  @EnumSource(ShaclOutputFormat.class)
  public void everyFormatRoundTrips(final ShaclOutputFormat format) {
    final Model model = validModel();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    renderer.render(model, format, out);

    assertThat(out.size() > 0, is(true));
    final Model parsed = ModelFactory.createDefaultModel();
    RDFDataMgr.read(parsed, new ByteArrayInputStream(out.toByteArray()), langOf(format));
    assertThat(format.name(), parsed.isIsomorphicWith(model), is(true));
  }

  /**
   * The supported set is the text RDF languages that Jena registers, apart from the binary formats,
   * TriX, SHACL Compact Syntax and the JSON-LD 1.1 variant of JSON-LD. A Jena upgrade that adds or
   * removes a text language fails here instead of silently changing the supported set.
   */
  @Test
  public void formatsMatchJenaWriterRegistry() {
    final Set<String> registered =
        RDFWriterRegistry.registeredFormats().stream()
            .map(RDFFormat::getLang)
            .map(Lang::getName)
            .collect(Collectors.toCollection(TreeSet::new));
    registered.removeAll(
        Set.of("TriX", "RDF-THRIFT", "RDF-PROTO", "SHACLC", "rdf/null", "JSON-LD-11"));

    final Set<String> supported =
        Arrays.stream(ShaclOutputFormat.values())
            .map(format -> langOf(format).getName())
            .collect(Collectors.toCollection(TreeSet::new));

    assertThat(registered, is(supported));
    for (final ShaclOutputFormat format : ShaclOutputFormat.values()) {
      assertThat(RDFWriterRegistry.contains(ShaclRenderer.jenaFormat(format)), is(true));
      assertThat(RDFLanguages.nameToLang(langOf(format).getName()) != null, is(true));
    }
  }

  @Test
  public void invalidGraphWritesNothing() {
    final Model model = ModelFactory.createDefaultModel();
    final Resource shape = model.createResource(EX + "T");
    shape.addProperty(RDF.type, SHACLM.NodeShape);
    // A property shape must be a node, not a literal
    shape.addProperty(SHACLM.property, "not a shape");
    final ByteArrayOutputStream out = new ByteArrayOutputStream();

    final ExecutionRuntimeException e =
        assertThrows(
            ExecutionRuntimeException.class,
            () -> renderer.render(model, ShaclOutputFormat.turtle, out));

    assertThat(e.getMessage(), containsString("not valid SHACL"));
    assertThat(out.size(), is(0));
  }

  @Test
  public void nonAsciiNamesAreWrittenAsUtf8() {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    renderer.render(validModel(), ShaclOutputFormat.turtle, out);

    final byte[] expected = "Ünïcödé – 名前".getBytes(StandardCharsets.UTF_8);
    final String text = out.toString(StandardCharsets.UTF_8);
    assertThat(text, containsString("Ünïcödé – 名前"));
    assertThat(indexOf(out.toByteArray(), expected) >= 0, is(true));
  }

  @Test
  public void validGraphIsWritten() {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    renderer.render(validModel(), ShaclOutputFormat.turtle, out);

    final String text = out.toString(StandardCharsets.UTF_8);
    assertThat(text, containsString("sh:NodeShape"));
    assertThat(text, containsString("<" + EX + "PUBLIC/BÜCHER>"));
  }
}
