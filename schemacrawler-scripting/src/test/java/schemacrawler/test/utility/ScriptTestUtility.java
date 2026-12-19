/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility;

import static schemacrawler.test.ExecutableTestUtility.executableExecution;
import static schemacrawler.test.ExecutableTestUtility.executableOf;
import static schemacrawler.test.utility.CommandlineTestUtility.commandlineExecution;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import schemacrawler.schemacrawler.SchemaRetrievalOptions;
import schemacrawler.schemacrawler.SchemaRetrievalOptionsBuilder;
import schemacrawler.tools.command.template.options.TemplateLanguageType;
import schemacrawler.tools.executable.SchemaCrawlerExecutable;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import schemacrawler.tools.options.OutputOptions;
import schemacrawler.tools.options.OutputOptionsBuilder;
import us.fatehi.test.utility.DatabaseConnectionInfo;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@Tag("graphviz")
public class ScriptTestUtility {

  public static Path commandLineScriptExecution(
      final DatabaseConnectionInfo connectionInfo, final String script) throws Exception {
    final Map<String, String> argsMap = additionalArgsMap();
    argsMap.put("--script", script);
    // argsMap.put("--log-level", "ALL");
    return commandlineExecution(connectionInfo, "script", argsMap, "text");
  }

  public static Path commandLineTemplateExecution(
      final DatabaseConnectionInfo connectionInfo,
      final TemplateLanguageType templateLanguage,
      final String template)
      throws Exception {
    final Map<String, String> argsMap = additionalArgsMap();
    argsMap.put("--template", template);
    argsMap.put("--templating-language", templateLanguage.name());
    argsMap.put("--title", "FROM TEST: Database Schema Diagram");
    return commandlineExecution(connectionInfo, "template", argsMap, "text");
  }

  public static Path scriptExecution(
      final DatabaseConnectionSource connectionSource, final String script) throws Exception {

    final SchemaRetrievalOptions schemaRetrievalOptions =
        SchemaRetrievalOptionsBuilder.newSchemaRetrievalOptions();

    final OutputOptions outputOptions = OutputOptionsBuilder.builder().toOptions();

    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("script", script);

    final SchemaCrawlerExecutable executable = executableOf("script");
    executable.setAdditionalConfiguration(additionalConfig);
    executable.setSchemaCrawlerOptions(
        executable.getSchemaCrawlerOptions().withTitle("FROM TEST: Database Schema Diagram"));
    executable.setSchemaRetrievalOptions(schemaRetrievalOptions);
    executable.setOutputOptions(outputOptions);

    return executableExecution(connectionSource, executable, "text");
  }

  public static Path templateExecution(
      final DatabaseConnectionSource connectionSource,
      final TemplateLanguageType templateLanguage,
      final String templateResource)
      throws Exception {

    final OutputOptions outputOptions = OutputOptionsBuilder.builder().toOptions();

    final Config additionalConfig = ConfigUtility.newConfig();
    additionalConfig.put("template", templateResource);
    additionalConfig.put("templating-language", templateLanguage.name());

    final SchemaCrawlerExecutable executable = executableOf("template");
    executable.setAdditionalConfiguration(additionalConfig);
    executable.setSchemaCrawlerOptions(
        executable.getSchemaCrawlerOptions().withTitle("FROM TEST: Database Schema Diagram"));
    executable.setSchemaRetrievalOptions(schemaRetrievalOptionsDefault);
    executable.setOutputOptions(outputOptions);

    return executableExecution(connectionSource, executable, "text");
  }

  private static Map<String, String> additionalArgsMap() {
    final Map<String, String> argsMap = new HashMap<>();
    argsMap.put("--schemas", "((?!FOR_LINT).)*");
    argsMap.put("--info-level", "standard");
    return argsMap;
  }
}
