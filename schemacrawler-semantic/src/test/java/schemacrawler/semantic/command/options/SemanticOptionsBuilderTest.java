/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command.options;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;

/** Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. */
public class SemanticOptionsBuilderTest {

  private static final String PREFIXED = "schemacrawler.rdf.base-iri";

  @Test
  public void bareKey() {
    final Config config =
        ConfigUtility.fromMap(Map.of("base-iri", "https://data.example.com/shop"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://data.example.com/shop/"));
  }

  @Test
  public void bareKeyWinsOverThePrefixedKey() {
    final Config config =
        ConfigUtility.fromMap(
            Map.of(
                "base-iri",
                "https://bare.example.com/",
                PREFIXED,
                "https://prefixed.example.com/"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://bare.example.com/"));
  }

  @Test
  public void blankValueGivesTheDefault() {
    final Config config = ConfigUtility.fromMap(Map.of("base-iri", "   "));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://example.org/db/"));
  }

  @Test
  public void databaseScopeDefaultsAndBlankGivesTheDefault() {
    assertThat(SemanticOptionsBuilder.builder().toOptions().databaseScope(), is("*"));
    final Config blank = ConfigUtility.fromMap(Map.of("database-scope", "   "));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(blank).toOptions().databaseScope(), is("*"));
  }

  @Test
  public void databaseScopeIsReadFromEitherKeyAndTheCommandLineKeyWins() {
    final Config prefixed =
        ConfigUtility.fromMap(Map.of("schemacrawler.rdf.database-scope", " example.com/books "));
    final SemanticOptions options =
        SemanticOptionsBuilder.builder().fromConfig(prefixed).toOptions();
    assertThat(options.databaseScope(), is("example.com/books"));
    assertThat(SemanticOptionsBuilder.builder().fromOptions(options).toOptions(), is(options));
    assertThat(
        SemanticOptionsBuilder.builder()
            .fromOptions(options)
            .toConfig()
            .getStringValue("schemacrawler.rdf.database-scope", ""),
        is("example.com/books"));

    final Config both =
        ConfigUtility.fromMap(
            Map.of(
                "database-scope",
                "example.com/bare",
                "schemacrawler.rdf.database-scope",
                "example.com/prefixed"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(both).toOptions().databaseScope(),
        is("example.com/bare"));
  }

  @Test
  public void defaults() {
    final SemanticOptions options = SemanticOptionsBuilder.builder().toOptions();
    assertThat(options.baseIri(), is("https://example.org/db/"));
  }

  @Test
  public void emptyAndNullConfigKeepTheDefault() {
    assertThat(
        SemanticOptionsBuilder.builder()
            .fromConfig(ConfigUtility.newConfig())
            .toOptions()
            .baseIri(),
        is("https://example.org/db/"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(null).toOptions().baseIri(),
        is("https://example.org/db/"));
  }

  @Test
  public void facetsAreReadFromAnArrayAndACollection() {
    // The command line splits the value at commas, and gives an array of facets
    final Config fromArray =
        ConfigUtility.fromMap(
            Map.of("facets", new SemanticFacet[] {SemanticFacet.shapes, SemanticFacet.concepts}));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(fromArray).toOptions().facets(),
        is(List.of(SemanticFacet.shapes, SemanticFacet.concepts)));
    final Config fromList = ConfigUtility.fromMap(Map.of("facets", List.of(SemanticFacet.shapes)));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(fromList).toOptions().facets(),
        is(List.of(SemanticFacet.shapes)));
    final Config empty = ConfigUtility.fromMap(Map.of("facets", new SemanticFacet[0]));
    assertThrows(
        ConfigurationException.class, () -> SemanticOptionsBuilder.builder().fromConfig(empty));
  }

  @Test
  public void facetsAreReadFromTheCommandLineKeyInTheOrderListed() {
    final Config config = ConfigUtility.fromMap(Map.of("facets", "shapes,Concepts"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().facets(),
        is(List.of(SemanticFacet.shapes, SemanticFacet.concepts)));
  }

  @Test
  public void facetsAreReadFromThePrefixedKeyAndTheCommandLineKeyWins() {
    final Config prefixed = ConfigUtility.fromMap(Map.of("schemacrawler.rdf.facets", "concepts"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(prefixed).toOptions().facets(),
        is(List.of(SemanticFacet.concepts)));
    final Config both =
        ConfigUtility.fromMap(Map.of("facets", "shapes", "schemacrawler.rdf.facets", "concepts"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(both).toOptions().facets(),
        is(List.of(SemanticFacet.shapes)));
  }

  @Test
  public void facetsDefaultToAll() {
    assertThat(
        SemanticOptionsBuilder.builder().toOptions().facets(), is(List.of(SemanticFacet.values())));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(ConfigUtility.newConfig()).toOptions().facets(),
        is(List.of(SemanticFacet.values())));
  }

  @Test
  public void facetsSurviveACopyAndAConfigRoundTrip() {
    final SemanticOptions options =
        SemanticOptionsBuilder.builder().withFacets(List.of(SemanticFacet.shapes)).toOptions();

    assertThat(
        SemanticOptionsBuilder.builder().fromOptions(options).toOptions().facets(),
        is(List.of(SemanticFacet.shapes)));
    final Config config = SemanticOptionsBuilder.builder().fromOptions(options).toConfig();
    assertThat(config.getStringValue("schemacrawler.rdf.facets", ""), is("shapes"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().facets(),
        is(List.of(SemanticFacet.shapes)));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "not an iri",
        "#frag",
        "relative/path",
        "https://example.org/db#",
        "https://example.org/db#x",
        "mailto:someone@example.org",
        "https://exa mple.org/"
      })
  public void invalidBaseIriFailsAndNamesTheValue(final String value) {
    final ConfigurationException e =
        assertThrows(
            ConfigurationException.class,
            () ->
                SemanticOptionsBuilder.builder()
                    .fromConfig(ConfigUtility.fromMap(Map.of("base-iri", value))));
    assertThat(e.getMessage(), containsString("<" + value + ">"));
  }

  @Test
  public void invalidBaseIriFromTheBuilderMethod() {
    assertThrows(
        ConfigurationException.class,
        () -> SemanticOptionsBuilder.builder().withBaseIri("not an iri"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "_",
        "books",
        "Example.com/books",
        "example.com/my books",
        "0B9F4C1E-6A2D-4F7B-9C31-5E8A2D4B7F10"
      })
  public void invalidDatabaseScopeNamesTheValueAndTheValidForms(final String value) {
    final Config config = ConfigUtility.fromMap(Map.of("database-scope", value));
    final ConfigurationException e =
        assertThrows(
            ConfigurationException.class,
            () -> SemanticOptionsBuilder.builder().fromConfig(config));
    assertThat(e.getMessage(), containsString("<" + value + ">"));
    assertThat(e.getMessage(), containsString("UUID, or domain/name"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "shapes,vocabulary", "shapes,"})
  public void invalidFacetsAreRejectedAndTheMessageListsTheValidOnes(final String value) {
    final Config config = ConfigUtility.fromMap(Map.of("facets", value));
    final ConfigurationException e =
        assertThrows(
            ConfigurationException.class,
            () -> SemanticOptionsBuilder.builder().fromConfig(config));
    assertThat(e.getMessage(), containsString("concepts, shapes"));
  }

  @Test
  public void noFacetsAreRejected() {
    assertThrows(
        ConfigurationException.class, () -> SemanticOptionsBuilder.builder().withFacets(List.of()));
    assertThrows(
        IllegalArgumentException.class,
        () -> new SemanticOptions("https://a.org/", List.of(), "*"));
  }

  @Test
  public void nullFacetsMeanAllFacets() {
    assertThat(
        new SemanticOptions("https://a.org/", null, "*").facets(),
        is(List.of(SemanticFacet.values())));
  }

  @Test
  public void prefixedKey() {
    final Config config = ConfigUtility.fromMap(Map.of(PREFIXED, "https://data.example.com/shop/"));
    assertThat(
        SemanticOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://data.example.com/shop/"));
  }

  @Test
  public void roundTrip() {
    final SemanticOptions options =
        SemanticOptionsBuilder.builder().withBaseIri("https://a.org/x").toOptions();

    final SemanticOptions copy = SemanticOptionsBuilder.builder().fromOptions(options).toOptions();
    assertThat(copy, is(options));
    assertThat(
        SemanticOptionsBuilder.builder().fromOptions(null).toOptions().baseIri(),
        is("https://example.org/db/"));

    final Config config = SemanticOptionsBuilder.builder().fromOptions(options).toConfig();
    assertThat(config.getStringValue(PREFIXED, ""), is("https://a.org/x/"));
  }

  @Test
  public void trailingSlashIsAddedOnlyWhenMissing() {
    assertThat(
        SemanticOptionsBuilder.builder().withBaseIri("http://a.org/b").toOptions().baseIri(),
        is("http://a.org/b/"));
    assertThat(
        SemanticOptionsBuilder.builder().withBaseIri("http://a.org/b/").toOptions().baseIri(),
        is("http://a.org/b/"));
    assertThat(
        SemanticOptionsBuilder.builder().withBaseIri(" http://a.org ").toOptions().baseIri(),
        is("http://a.org/"));
  }
}
