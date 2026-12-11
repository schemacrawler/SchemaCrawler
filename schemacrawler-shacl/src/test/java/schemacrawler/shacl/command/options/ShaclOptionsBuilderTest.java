/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.command.options;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schemacrawler.exceptions.ConfigurationException;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;

/** Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. */
public class ShaclOptionsBuilderTest {

  private static final String PREFIXED = "schemacrawler.shacl.base-iri";

  @Test
  public void bareKey() {
    final Config config =
        ConfigUtility.fromMap(Map.of("base-iri", "https://data.example.com/shop"));
    assertThat(
        ShaclOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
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
        ShaclOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://bare.example.com/"));
  }

  @Test
  public void blankValueGivesTheDefault() {
    final Config config = ConfigUtility.fromMap(Map.of("base-iri", "   "));
    assertThat(
        ShaclOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://example.org/db/"));
  }

  @Test
  public void defaults() {
    final ShaclOptions options = ShaclOptionsBuilder.builder().toOptions();
    assertThat(options.baseIri(), is("https://example.org/db/"));
  }

  @Test
  public void emptyAndNullConfigKeepTheDefault() {
    assertThat(
        ShaclOptionsBuilder.builder().fromConfig(ConfigUtility.newConfig()).toOptions().baseIri(),
        is("https://example.org/db/"));
    assertThat(
        ShaclOptionsBuilder.builder().fromConfig(null).toOptions().baseIri(),
        is("https://example.org/db/"));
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
                ShaclOptionsBuilder.builder()
                    .fromConfig(ConfigUtility.fromMap(Map.of("base-iri", value))));
    assertThat(e.getMessage(), containsString("<" + value + ">"));
  }

  @Test
  public void invalidBaseIriFromTheBuilderMethod() {
    assertThrows(
        ConfigurationException.class,
        () -> ShaclOptionsBuilder.builder().withBaseIri("not an iri"));
  }

  @Test
  public void prefixedKey() {
    final Config config = ConfigUtility.fromMap(Map.of(PREFIXED, "https://data.example.com/shop/"));
    assertThat(
        ShaclOptionsBuilder.builder().fromConfig(config).toOptions().baseIri(),
        is("https://data.example.com/shop/"));
  }

  @Test
  public void roundTrip() {
    final ShaclOptions options =
        ShaclOptionsBuilder.builder().withBaseIri("https://a.org/x").toOptions();

    final ShaclOptions copy = ShaclOptionsBuilder.builder().fromOptions(options).toOptions();
    assertThat(copy, is(options));
    assertThat(
        ShaclOptionsBuilder.builder().fromOptions(null).toOptions().baseIri(),
        is("https://example.org/db/"));

    final Config config = ShaclOptionsBuilder.builder().fromOptions(options).toConfig();
    assertThat(config.getStringValue(PREFIXED, ""), is("https://a.org/x/"));
  }

  @Test
  public void trailingSlashIsAddedOnlyWhenMissing() {
    assertThat(
        ShaclOptionsBuilder.builder().withBaseIri("http://a.org/b").toOptions().baseIri(),
        is("http://a.org/b/"));
    assertThat(
        ShaclOptionsBuilder.builder().withBaseIri("http://a.org/b/").toOptions().baseIri(),
        is("http://a.org/b/"));
    assertThat(
        ShaclOptionsBuilder.builder().withBaseIri(" http://a.org ").toOptions().baseIri(),
        is("http://a.org/"));
  }
}
