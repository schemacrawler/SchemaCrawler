/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. */
public class RdfOutputFormatTest {

  @Test
  public void aliasesAreListed() {
    assertThat(
        RdfOutputFormat.aliases(),
        contains(
            "ttl=turtle", "nt=ntriples", "rdf=rdfxml", "xml=rdfxml", "rj=rdfjson", "nq=nquads"));
    assertThat(RdfOutputFormat.supportedFormats().contains("ttl"), is(false));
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
    assertThat(RdfOutputFormat.fromFormatOrNull(value), is(RdfOutputFormat.valueOf(expected)));
    assertThat(RdfOutputFormat.isSupportedFormat(value), is(true));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "text", "TEXT", "turtle", "Turtle"})
  public void blankTextAndTurtleResolveToTurtle(final String value) {
    assertThat(RdfOutputFormat.fromFormatOrNull(value), is(RdfOutputFormat.turtle));
    assertThat(RdfOutputFormat.isSupportedFormat(value), is(true));
  }

  @Test
  public void commentMarkers() {
    for (final RdfOutputFormat format :
        new RdfOutputFormat[] {
          RdfOutputFormat.turtle,
          RdfOutputFormat.ntriples,
          RdfOutputFormat.nquads,
          RdfOutputFormat.trig
        }) {
      assertThat(format.name(), format.commentMarker().orElse(null), is("#"));
    }
    for (final RdfOutputFormat format :
        new RdfOutputFormat[] {
          RdfOutputFormat.rdfxml, RdfOutputFormat.jsonld, RdfOutputFormat.rdfjson
        }) {
      assertThat(format.name(), format.commentMarker().isPresent(), is(false));
    }
  }

  @Test
  public void matchingIgnoresCase() {
    assertThat(RdfOutputFormat.fromFormatOrNull("JsonLd"), is(RdfOutputFormat.jsonld));
    assertThat(RdfOutputFormat.fromFormatOrNull("NQUADS"), is(RdfOutputFormat.nquads));
    assertThat(RdfOutputFormat.fromFormatOrNull("RdfXml"), is(RdfOutputFormat.rdfxml));
  }

  @Test
  public void nullResolvesToTurtle() {
    assertThat(RdfOutputFormat.fromFormatOrNull(null), is(RdfOutputFormat.turtle));
  }

  @Test
  public void outputFormatMethods() {
    for (final RdfOutputFormat format : RdfOutputFormat.values()) {
      assertThat(format.getFormat(), is(format.name()));
      assertThat(format.getFormats().get(0), is(format.name()));
      assertThat(format.getDescription().isBlank(), is(false));
      assertThat(format.jenaFormatName().isBlank(), is(false));
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"shaclc", "trix", "rdfthrift", "rdfproto", "okf", "html", "json", "ttl2"})
  public void rejectedNames(final String value) {
    assertThat(RdfOutputFormat.fromFormatOrNull(value), is(nullValue()));
    assertThat(RdfOutputFormat.isSupportedFormat(value), is(false));
  }

  @Test
  public void sevenFormatsInOrder() {
    assertThat(
        RdfOutputFormat.supportedFormats(),
        contains("turtle", "ntriples", "rdfxml", "jsonld", "rdfjson", "trig", "nquads"));
  }
}
