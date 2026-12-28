/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.template;

import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schema.Catalog;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.command.template.TemplateCommand;
import schemacrawler.tools.command.template.options.TemplateLanguageOptionsBuilder;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptionsBuilder;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.utility.SerializedCatalogUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class SnapshotTemplateTest {

  @TempDir private Path tempDir;

  @ParameterizedTest
  @ValueSource(strings = {"plantuml", "mermaid", "dbml", "quickdbd"})
  @DisplayName("Diagram templates need no connection, and give the same names from a snapshot")
  public void diagramTemplate(
      final String template, final DatabaseConnectionSource connectionSource) throws Exception {
    final Catalog catalog =
        getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel);

    final Path snapshotFile = tempDir.resolve("snapshot.ser");
    try (final OutputStream out =
        Files.newOutputStream(snapshotFile, WRITE, CREATE, TRUNCATE_EXISTING)) {
      SerializedCatalogUtility.saveCatalog(catalog, out);
    }
    final Catalog snapshot;
    try (final InputStream in = Files.newInputStream(snapshotFile)) {
      snapshot = SerializedCatalogUtility.readCatalog(in);
    }

    final String live = render(template, catalog, "live.txt");
    final String fromSnapshot = render(template, snapshot, "snapshot.txt");

    assertThat(live, containsStringIgnoringCase("authors"));
    assertThat(fromSnapshot, is(live));
  }

  private String render(final String template, final Catalog catalog, final String fileName)
      throws Exception {
    final Config config = ConfigUtility.newConfig();
    config.put("template", "/templates/%s.vm".formatted(template));
    config.put("templating-language", "velocity");

    final Path outputFile = tempDir.resolve(fileName);

    // No connection source is set on the command
    final TemplateCommand command = new TemplateCommand();
    command.setCatalog(catalog);
    command.setERModel(SchemaCrawlerUtility.buildERModel(catalog));
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFormatValue("text")
            .withOutputFile(outputFile)
            .toOptions());
    command.configure(TemplateLanguageOptionsBuilder.builder().fromConfig(config).toOptions());
    command.execute();

    return Files.readString(outputFile);
  }
}
