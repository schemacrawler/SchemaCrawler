/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter;

import static java.time.Instant.parse;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.scribe.okf.FrontMatterUtility.verified;
import static schemacrawler.scribe.renderer.JsonUtility.yamlMapper;

import org.junit.jupiter.api.Test;
import schemacrawler.scribe.okf.frontmatter.okf.Actor;
import schemacrawler.scribe.okf.frontmatter.okf.Generated;
import schemacrawler.scribe.okf.frontmatter.okf.LifecycleStatus;
import schemacrawler.scribe.okf.frontmatter.okf.SchemaCrawlerActor;
import schemacrawler.scribe.okf.frontmatter.okf.Verified;
import tools.jackson.databind.JsonNode;

public class FrontMatterRecordValidationTest {

  private final Actor scActor = new SchemaCrawlerActor().toActor();

  @Test
  public void actorIsAToolActor() {
    assertThat(new Actor("schemacrawler", "17.14.1").toString(), is("schemacrawler/17.14.1"));
    assertThat(scActor.toString(), matchesPattern("[^\\s/:]+/\\S+"));
    assertThrows(IllegalArgumentException.class, () -> new Actor("", "1.0"));
    assertThrows(IllegalArgumentException.class, () -> new Actor("tool", " "));
    assertThrows(IllegalArgumentException.class, () -> new Actor("human:tool", "1.0"));
    assertThrows(IllegalArgumentException.class, () -> new Actor("a/b", "1.0"));
    assertThrows(IllegalArgumentException.class, () -> new Actor("tool", "1 0"));
  }

  @Test
  public void generatedRecordValidatesActor() {
    assertThrows(
        NullPointerException.class, () -> new Generated(null, parse("2026-06-25T09:00:00Z")));
    assertDoesNotThrow(() -> new Generated(scActor, parse("2026-06-25T09:00:00Z")));
  }

  @Test
  public void verifiedRecordValidatesPresence() {
    assertThrows(NullPointerException.class, () -> new Verified(null));
    assertDoesNotThrow(() -> new Verified(scActor));
  }

  @Test
  public void verifiedIsAtTheGeneratedTimestamp() {
    final Generated generated = new Generated(scActor, parse("2026-06-25T09:00:00Z"));

    final Verified first = verified(generated);
    final Verified second = verified(generated);

    assertThat(first.at(), is(generated.at()));
    assertThat(first, is(second));
    assertThat(first.by(), is(generated.by()));
  }

  @Test
  public void verifiedFallsBackToCurrentTimeWithoutGenerated() {
    assertThat(verified(null).at(), is(notNullValue()));
  }

  @Test
  public void statusRoundTripsFromString() {
    assertThat(LifecycleStatus.fromString("stable"), is(LifecycleStatus.stable));
  }

  @Test
  public void recordsSerializeByAndAtOnly() {
    final Generated generated = new Generated(scActor, parse("2026-06-25T09:00:00Z"));
    final Verified verified = verified(generated);

    final JsonNode generatedJson = yamlMapper.valueToTree(generated);
    final JsonNode verifiedJson = yamlMapper.valueToTree(verified);

    assertThat(
        yamlMapper.treeToValue(generatedJson.get("by"), String.class), is(scActor.toString()));
    assertThat(generatedJson.get("at"), is(notNullValue()));
    assertThat(generatedJson.get("actor"), is(nullValue()));

    assertThat(
        yamlMapper.treeToValue(verifiedJson.get("by"), String.class), is(scActor.toString()));
    assertThat(verifiedJson.get("at"), is(notNullValue()));
    assertThat(verifiedJson.get("trust_tier"), is(nullValue()));
    assertThat(verifiedJson.get("actor"), is(nullValue()));
  }
}
