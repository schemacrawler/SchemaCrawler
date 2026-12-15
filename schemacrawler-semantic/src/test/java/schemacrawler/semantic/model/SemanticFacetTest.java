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
    assertThat(SemanticFacet.names(), is(List.of("header", "object-types", "shapes")));
    assertThat(SemanticFacet.object_types.cliName(), is("object-types"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"object-types", "Object-Types", "OBJECT_TYPES", " object_types "})
  public void parseAcceptsHyphensUnderscoresAndAnyCase(final String value) {
    assertThat(SemanticFacet.parse(value), is(SemanticFacet.object_types));
  }

  @Test
  public void parseListCountsADuplicateOnceAndKeepsTheOrderListed() {
    assertThat(
        SemanticFacet.parseList("shapes,header,SHAPES"),
        contains(SemanticFacet.shapes, SemanticFacet.header));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "shapes,", ",shapes", "shapes,,header"})
  public void parseListRejectsAnEmptyListAndEmptyEntries(final String value) {
    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> SemanticFacet.parseList(value));
    assertThat(e.getMessage(), containsString("header, object-types, shapes"));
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
    assertThat(e.getMessage(), containsString("header, object-types, shapes"));
  }
}
