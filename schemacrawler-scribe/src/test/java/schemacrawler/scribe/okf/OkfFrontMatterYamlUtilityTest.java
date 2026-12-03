/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.scribe.renderer.JsonUtility.yamlMapper;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.scribe.okf.frontmatter.github.GitHubPagesFrontMatter;
import schemacrawler.scribe.okf.frontmatter.okf.Actor;
import schemacrawler.scribe.okf.frontmatter.okf.Generated;
import schemacrawler.scribe.okf.frontmatter.okf.LifecycleStatus;
import schemacrawler.scribe.okf.frontmatter.okf.OkfFrontMatter;
import schemacrawler.scribe.okf.frontmatter.okf.SchemaCrawlerActor;
import schemacrawler.scribe.okf.frontmatter.okf.Verified;
import schemacrawler.scribe.okf.frontmatter.schemacrawler.SchemaCrawlerFrontMatter;
import schemacrawler.tools.utility.EntityModelType;
import schemacrawler.tools.utility.TableCounts;
import schemacrawler.tools.utility.TableTraits;
import tools.jackson.databind.JsonNode;

public class OkfFrontMatterYamlUtilityTest {

  @Test
  public void mergesFrontMatterAndOmitsOptionalFields() throws Exception {
    final FrontMatterYamlUtility utility = new FrontMatterYamlUtility();
    final Actor actor = new SchemaCrawlerActor().toActor();
    final OkfFrontMatter okfFrontMatter =
        new OkfFrontMatter(
            "table",
            "PUBLIC.BOOKS",
            "Books table",
            null,
            List.of("table", "has_triggers"),
            new Generated(actor, Instant.parse("2026-01-01T00:00:00Z")),
            new Verified(actor),
            LifecycleStatus.stable);
    final GitHubPagesFrontMatter gitHubPagesFrontMatter =
        new GitHubPagesFrontMatter("books", "Books table", true, true);
    final SchemaCrawlerFrontMatter schemaCrawlerFrontMatter =
        new SchemaCrawlerFrontMatter(
            "PUBLIC.BOOKS", "BOOKS", null, new TableCounts(2, 3, 0, 1, 1, null), null);

    final String yaml =
        utility.toYamlString(okfFrontMatter, gitHubPagesFrontMatter, schemaCrawlerFrontMatter);
    final JsonNode parsed = yamlMapper.readTree(yaml);

    assertThat(yamlMapper.treeToValue(parsed.get("type"), String.class), is("table"));
    assertThat(parsed.get("resource"), is(nullValue()));
    assertThat(yamlMapper.treeToValue(parsed.get("tags").get(1), String.class), is("has_triggers"));
    assertThat(parsed.get("generated"), is(notNullValue()));
    assertThat(parsed.get("verified"), is(notNullValue()));
    final JsonNode schemaCrawler = parsed.get("x-schemacrawler");
    assertThat(schemaCrawler, is(notNullValue()));
    assertThat(schemaCrawler.get("schema"), is(notNullValue()));
    assertThat(schemaCrawler.get("name"), is(notNullValue()));
    assertThat(schemaCrawler.get("counts"), is(notNullValue()));
    assertThat(schemaCrawler.get("counts").get("row_count"), is(nullValue()));
    assertThat(schemaCrawler.get("complete_type"), is(nullValue()));
    assertThat(schemaCrawler.get("entity_type"), is(nullValue()));
    assertThat(parsed.get("schema"), is(nullValue()));
    assertThat(parsed.get("name"), is(nullValue()));
    assertThat(parsed.get("counts"), is(nullValue()));
    assertThat(
        yamlMapper.treeToValue(parsed.get("verified").get("by"), String.class),
        is(actor.toString()));
    assertThat(parsed.get("verified").get("actor"), is(nullValue()));
    assertThat(parsed.get("generated").get("actor"), is(nullValue()));
    assertThat(parsed.get("showMiniToc").asBoolean(), is(true));
    assertThat(parsed.get("allowTitleToDifferFromFilename").asBoolean(), is(true));
  }

  @Test
  public void omitsSchemaCrawlerSectionWhenNotProvided() throws Exception {
    final FrontMatterYamlUtility utility = new FrontMatterYamlUtility();
    final Actor actor = new SchemaCrawlerActor().toActor();
    final OkfFrontMatter okfFrontMatter =
        new OkfFrontMatter(
            "report",
            "Report",
            "Report",
            null,
            List.of(),
            new Generated(actor, Instant.parse("2026-01-01T00:00:00Z")),
            new Verified(actor),
            LifecycleStatus.stable);
    final GitHubPagesFrontMatter gitHubPagesFrontMatter =
        new GitHubPagesFrontMatter("Report", "Report", false, true);

    final JsonNode parsed =
        yamlMapper.readTree(utility.toYamlString(okfFrontMatter, gitHubPagesFrontMatter, null));

    assertThat(parsed.get("x-schemacrawler"), is(nullValue()));
    assertThat(parsed.get("schema"), is(nullValue()));
    assertThat(parsed.get("name"), is(nullValue()));
    assertThat(parsed.get("counts"), is(nullValue()));
    assertThat(parsed.get("entity_type"), is(nullValue()));
  }

  @Test
  public void validatesRequiredFields() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new OkfFrontMatter(
                " ",
                "PUBLIC.BOOKS",
                "Books table",
                null,
                List.of("table"),
                null,
                null,
                LifecycleStatus.stable));
    assertThrows(IllegalArgumentException.class, () -> LifecycleStatus.fromString("invalid"));
  }

  @Test
  public void tableAttributesAreConvertedToSnakeCaseTags() {
    final FrontMatterYamlUtility utility = new FrontMatterYamlUtility();
    final TableTraits tableAttributes =
        new TableTraits(true, true, false, true, false, null, EntityModelType.strong_entity);

    assertThat(
        utility.toTags(tableAttributes),
        is(List.of("no_primary_key", "no_foreign_keys", "self_referencing", "strong_entity")));
  }
}
