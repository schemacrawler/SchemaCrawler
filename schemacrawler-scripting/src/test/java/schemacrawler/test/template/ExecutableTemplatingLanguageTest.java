/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.template;

import static org.hamcrest.MatcherAssert.assertThat;
import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.ExecutableTestUtility.executableOf;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;
import static us.fatehi.test.utility.TestUtility.copyResourceToTempFile;
import static us.fatehi.test.utility.extensions.FileHasContent.classpathResource;
import static us.fatehi.test.utility.extensions.FileHasContent.hasSameContentAs;
import static us.fatehi.test.utility.extensions.FileHasContent.outputOf;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.test.utility.extensions.AssertNoSystemErrOutput;
import us.fatehi.test.utility.extensions.AssertNoSystemOutOutput;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@AssertNoSystemErrOutput
@AssertNoSystemOutOutput
@WithTestDatabase
public class ExecutableTemplatingLanguageTest {

  private static Path executableTemplateFromFile(
      final DatabaseConnectionSource connectionSource, final String language, final Path scriptFile)
      throws Exception {

    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("template", scriptFile.toString());
    additionalConfig.put("templating-language", language);

    final SchemaCrawlerExecutable executable = executableOf("template");
    executable.setAdditionalConfiguration(additionalConfig);
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setSchemaCrawlerOptions(
        executable.getSchemaCrawlerOptions().withTitle("FROM TEST: Database Schema Diagram"));

    return executableExecution(connectionSource, executable, "text");
  }

  @Test
  public void executableVelocity(final DatabaseConnectionSource connectionSource) throws Exception {
    final Path scriptFile = copyResourceToTempFile("/plaintextschema.vm");
    assertThat(
        outputOf(executableTemplateFromFile(connectionSource, "velocity", scriptFile)),
        hasSameContentAs(classpathResource("executableForVelocity.txt")));
  }
}
