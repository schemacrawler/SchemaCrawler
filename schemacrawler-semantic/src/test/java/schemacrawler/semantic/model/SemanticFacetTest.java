/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. */
public class SemanticFacetTest {

  @Test
  public void namesUseHyphens() {
    assertThat(SemanticFacet.names(), is(List.of("concepts", "shapes")));
    assertThat(SemanticFacet.concepts.cliName(), is("concepts"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"concepts", "Concepts", "CONCEPTS", " concepts "})
  public void parseAcceptsConceptsIgnoringCase(final String value) {
    assertThat(SemanticFacet.parse(value), is(SemanticFacet.concepts));
  }

  @Test
  public void parseListCountsADuplicateOnceAndKeepsTheOrderListed() {
    assertThat(
        SemanticFacet.parseList("shapes,concepts,SHAPES"),
        contains(SemanticFacet.shapes, SemanticFacet.concepts));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "shapes,", ",shapes", "shapes,,concepts"})
  public void parseListRejectsAnEmptyListAndEmptyEntries(final String value) {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> SemanticFacet.parseList(value));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
  }

  @Test
  public void parseListRejectsAnUnknownFacet() {
    final IllegalArgumentException e =
        assertThrows(
            IllegalArgumentException.class, () -> SemanticFacet.parseList("shapes,vocabulary"));
    assertThat(e.getMessage(), containsString("vocabulary"));
  }

  @Test
  public void parseRejectsAnUnknownFacetAndListsTheValidOnes() {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> SemanticFacet.parse("vocabulary"));
    assertThat(e.getMessage(), containsString("vocabulary"));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"header", "object-types", "object_types"})
  public void parseRejectsTheRetiredObjectTypesNames(final String value) {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> SemanticFacet.parse(value));
    assertThat(e.getMessage(), containsString(value));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
  }
}
