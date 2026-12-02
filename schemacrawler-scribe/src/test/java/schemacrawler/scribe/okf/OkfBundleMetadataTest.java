/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static schemacrawler.scribe.renderer.JsonUtility.yamlMapper;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.scribe.command.options.ScribeOptions;
import schemacrawler.scribe.command.options.ScribeOptionsBuilder;
import schemacrawler.scribe.renderer.ScribeMessages;
import schemacrawler.scribe.renderer.ScribeSupport;
import schemacrawler.test.utility.StubExecutionState;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.lint.Lints;
import tools.jackson.databind.JsonNode;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class OkfBundleMetadataTest {

  private static JsonNode frontMatterOf(final String content) {
    assertThat(content, startsWith("---"));
    final int frontMatterEnd = content.indexOf("---", 3);
    assertThat(frontMatterEnd > 3, is(true));
    return yamlMapper.readTree(content.substring(3, frontMatterEnd));
  }

  private static void render(
      final DatabaseConnectionSource connectionSource,
      final Path outputDirectory,
      final ScribeOptions options)
      throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    final ScribeSupport support =
        new ScribeSupport(new StubExecutionState(catalog), options, new Lints(List.of()));
    new OpenKnowledgeFormatRenderer()
        .render(support, new BundleDirectoryOutput(outputDirectory, true));
  }

  @Test
  public void rootIndexDeclaresOkfVersion(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final ScribeOptions options =
        ScribeOptionsBuilder.builder().withLocale(Locale.ENGLISH).toOptions();
    render(connectionSource, tempDir, options);

    final String content = Files.readString(tempDir.resolve("index.md"));
    final JsonNode frontMatter = frontMatterOf(content);
    final ScribeMessages msg = new ScribeMessages(Locale.ENGLISH);

    final JsonNode version = frontMatter.get("okf_version");
    assertThat(version, is(notNullValue()));
    assertThat(version.isString(), is(true));
    assertThat(version.asString(), is("0.3"));
    assertThat(frontMatter.get("title").asString(), is(msg.labelDatabaseSchema()));
    assertThat(frontMatter.get("description").asString(), is(msg.labelBundleDescription()));
    assertThat(frontMatter.get("license"), is(nullValue()));
    assertThat(content, containsString("# " + msg.labelDatabaseSchema()));
  }

  @Test
  public void rootIndexEscapesTheProvidedTitle(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final String title = "Books: the \"Database\" # 1";
    final ScribeOptions options =
        ScribeOptionsBuilder.builder().withLocale(Locale.ENGLISH).withTitle(title).toOptions();
    render(connectionSource, tempDir, options);

    final JsonNode frontMatter = frontMatterOf(Files.readString(tempDir.resolve("index.md")));

    assertThat(frontMatter.get("title").asString(), is(title));
  }

  @Test
  public void rootDescriptionIsLocalized(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final Locale french = Locale.FRENCH;
    final ScribeOptions options = ScribeOptionsBuilder.builder().withLocale(french).toOptions();
    render(connectionSource, tempDir, options);

    final JsonNode frontMatter = frontMatterOf(Files.readString(tempDir.resolve("index.md")));
    final String description = frontMatter.get("description").asString();

    assertThat(description, is(new ScribeMessages(french).labelBundleDescription()));
    assertThat(description, is(not(new ScribeMessages(Locale.ENGLISH).labelBundleDescription())));
  }

  @Test
  public void subdirectoryIndexesHaveNoFrontMatter(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    final ScribeOptions options =
        ScribeOptionsBuilder.builder().withLocale(Locale.ENGLISH).toOptions();
    render(connectionSource, tempDir, options);

    for (final String path : List.of("tables/index.md", "routines/index.md", "reports/index.md")) {
      final Path indexFile = tempDir.resolve(path);
      assertThat(path + " exists", Files.exists(indexFile), is(true));
      assertThat(path, Files.readString(indexFile), not(startsWith("---")));
    }
  }

  @Test
  public void regeneratingOverwritesAHandEditedRootIndex(
      final DatabaseConnectionSource connectionSource, @TempDir final Path tempDir)
      throws Exception {
    Files.writeString(
        tempDir.resolve("index.md"),
        "---\nokf_version: \"0.2\"\nlicense: MIT\nx-custom: keep\n---\n\n# Hand written\n");
    final ScribeOptions options =
        ScribeOptionsBuilder.builder().withLocale(Locale.ENGLISH).toOptions();
    render(connectionSource, tempDir, options);

    final String content = Files.readString(tempDir.resolve("index.md"));
    final JsonNode frontMatter = frontMatterOf(content);

    assertThat(frontMatter.get("okf_version").asString(), is("0.3"));
    assertThat(frontMatter.get("license"), is(nullValue()));
    assertThat(frontMatter.get("x-custom"), is(nullValue()));
    assertThat(content, not(containsString("Hand written")));
  }
}
