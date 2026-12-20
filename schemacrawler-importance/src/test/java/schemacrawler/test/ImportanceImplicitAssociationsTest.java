package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.options.ImportanceReportOutputFormat;
import schemacrawler.schemacrawler.InfoLevel;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

/** Tests that the importance report reflects inferred associations only when they are requested. */
@WithTestDatabase
class ImportanceImplicitAssociationsTest {

  private static String importanceReport(
      final DatabaseConnectionSource connectionSource, final boolean implicitAssociations)
      throws Exception {
    final SchemaCrawlerOptions options =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLoadOptions(
                LoadOptionsBuilder.builder().withInfoLevel(InfoLevel.maximum).toOptions());

    final Config config = ConfigUtility.newConfig();
    config.put("max-important-tables", -1);
    config.put("max-clusters", -1);
    config.put("implicit-associations", implicitAssociations);

    final SchemaCrawlerExecutable executable = new SchemaCrawlerExecutable("importance");
    executable.setSchemaCrawlerOptions(options);
    executable.setAdditionalConfiguration(config);

    final Path output =
        executableExecution(connectionSource, executable, ImportanceReportOutputFormat.yaml);
    return Files.readString(output);
  }

  @Test
  @WithSystemProperty(key = "SC_WITHOUT_DATABASE_PLUGIN", value = "hsqldb")
  void reportDiffersWhenImplicitAssociationsAreRequested(
      final DatabaseConnectionSource connectionSource) throws Exception {
    final String without = importanceReport(connectionSource, false);
    final String with = importanceReport(connectionSource, true);

    assertThat(without.isBlank(), is(false));
    assertThat(with, not(is(without)));
  }
}
