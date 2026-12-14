/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. */
public class ShaclOutputFormatTest {

  @Test
  public void aliasesAreListed() {
    assertThat(
        ShaclOutputFormat.aliases(),
        contains(
            "ttl=turtle", "nt=ntriples", "rdf=rdfxml", "xml=rdfxml", "rj=rdfjson", "nq=nquads"));
    assertThat(ShaclOutputFormat.supportedFormats().contains("ttl"), is(false));
  }

  @ParameterizedTest
  @CsvSource({
    "ttl,turtle",
    "TTL,turtle",
    "nt,ntriples",
    "rdf,rdfxml",
    "xml,rdfxml",
    "rj,rdfjson",
    "nq,nquads",
    "trig,trig",
    "jsonld,jsonld"
  })
  public void aliasesResolveToTheirFormat(final String value, final String expected) {
    assertThat(ShaclOutputFormat.fromFormatOrNull(value), is(ShaclOutputFormat.valueOf(expected)));
    assertThat(ShaclOutputFormat.isSupportedFormat(value), is(true));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "text", "TEXT", "turtle", "Turtle"})
  public void blankTextAndTurtleResolveToTurtle(final String value) {
    assertThat(ShaclOutputFormat.fromFormatOrNull(value), is(ShaclOutputFormat.turtle));
    assertThat(ShaclOutputFormat.isSupportedFormat(value), is(true));
  }

  @Test
  public void commentMarkers() {
    for (final ShaclOutputFormat format :
        new ShaclOutputFormat[] {
          ShaclOutputFormat.turtle,
          ShaclOutputFormat.ntriples,
          ShaclOutputFormat.nquads,
          ShaclOutputFormat.trig
        }) {
      assertThat(format.name(), format.commentMarker().orElse(null), is("#"));
    }
    for (final ShaclOutputFormat format :
        new ShaclOutputFormat[] {
          ShaclOutputFormat.rdfxml, ShaclOutputFormat.jsonld, ShaclOutputFormat.rdfjson
        }) {
      assertThat(format.name(), format.commentMarker().isPresent(), is(false));
    }
  }

  @Test
  public void matchingIgnoresCase() {
    assertThat(ShaclOutputFormat.fromFormatOrNull("JsonLd"), is(ShaclOutputFormat.jsonld));
    assertThat(ShaclOutputFormat.fromFormatOrNull("NQUADS"), is(ShaclOutputFormat.nquads));
    assertThat(ShaclOutputFormat.fromFormatOrNull("RdfXml"), is(ShaclOutputFormat.rdfxml));
  }

  @Test
  public void nullResolvesToTurtle() {
    assertThat(ShaclOutputFormat.fromFormatOrNull(null), is(ShaclOutputFormat.turtle));
  }

  @Test
  public void outputFormatMethods() {
    for (final ShaclOutputFormat format : ShaclOutputFormat.values()) {
      assertThat(format.getFormat(), is(format.name()));
      assertThat(format.getFormats().get(0), is(format.name()));
      assertThat(format.getDescription().isBlank(), is(false));
      assertThat(format.jenaFormatName().isBlank(), is(false));
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"shaclc", "trix", "rdfthrift", "rdfproto", "okf", "html", "json", "ttl2"})
  public void rejectedNames(final String value) {
    assertThat(ShaclOutputFormat.fromFormatOrNull(value), is(nullValue()));
    assertThat(ShaclOutputFormat.isSupportedFormat(value), is(false));
  }

  @Test
  public void sevenFormatsInOrder() {
    assertThat(
        ShaclOutputFormat.supportedFormats(),
        contains("turtle", "ntriples", "rdfxml", "jsonld", "rdfjson", "trig", "nquads"));
  }
}
