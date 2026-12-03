/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.scribe.command.options.ScribeOptions;
import schemacrawler.scribe.command.options.ScribeOptionsBuilder;
import schemacrawler.scribe.model.CrossReferenceEntry;
import schemacrawler.scribe.renderer.ScribeSupport;
import schemacrawler.test.utility.StubExecutionState;
import schemacrawler.test.utility.crawl.LightCatalogUtility;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.tools.lint.Lints;
import schemacrawler.utility.MetaDataUtility.SimpleDatabaseObjectType;

public class OkfLinkEncodingTest {

  private static final Pattern LINK_TARGET = Pattern.compile("\\]\\(([^)]*)\\)");

  @Test
  public void linksToNonAsciiNamesArePercentEncoded(@TempDir final Path tempDir) throws Exception {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    final LightTable table = new LightTable(schema, "données");
    final Routine routine = new LightProcedure(schema, "rechercher_détails");
    final Catalog catalog = LightCatalogUtility.lightCatalog(table);
    final ScribeOptions options = ScribeOptionsBuilder.builder().toOptions();
    final ScribeSupport support =
        new ScribeSupport(new StubExecutionState(catalog), options, new Lints(List.of()));
    final FrontMatterSupport frontMatter = new FrontMatterSupport();
    support.transferState(frontMatter);

    final String resourcePath = "reports/cross-references.md";
    final Map<String, Object> model = new HashMap<>();
    model.put("support", support);
    model.put("msg", support.messages());
    model.put("resourcePath", resourcePath);
    model.put("frontMatter", frontMatter);
    model.put(
        "crossReferenceEntries",
        List.of(
            new CrossReferenceEntry(
                table,
                SimpleDatabaseObjectType.table,
                routine,
                SimpleDatabaseObjectType.procedure)));

    new TemplateRenderer(new BundleDirectoryOutput(tempDir, true))
        .writeTemplate("cross-references.ftl", model, resourcePath);
    final String content = Files.readString(tempDir.resolve(resourcePath));

    final String tableSlug = table.key().slug();
    final String routineSlug = routine.key().slug();
    assertThat(tableSlug, containsString("é"));

    final Matcher matcher = LINK_TARGET.matcher(content);
    int checkedLinks = 0;
    while (matcher.find()) {
      final String target = matcher.group(1);
      assertThat(target, matchesPattern("[\\x21-\\x7E]+"));
      final URI resolved = URI.create(resourcePath).resolve(URI.create(target));
      final String path = resolved.getPath();
      if (path.startsWith("tables/")) {
        assertThat(path, is("tables/" + tableSlug + ".md"));
        checkedLinks++;
      } else if (path.startsWith("routines/")) {
        assertThat(path, is("routines/" + routineSlug + ".md"));
        checkedLinks++;
      }
    }
    assertThat(checkedLinks > 0, is(true));
    assertThat(content, containsString("%C3%A9"));
    assertThat(content, not(containsString("](../tables/" + tableSlug)));
  }
}
