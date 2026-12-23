/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.plugins.dbconnectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.plugins.dbconnectors.model.AdditionalOptionDefinition;
import schemacrawler.plugins.dbconnectors.model.CommandlineOptionType;
import schemacrawler.plugins.dbconnectors.model.DatabaseConnectorDefinition;
import schemacrawler.plugins.dbconnectors.yaml.DatabasePluginYamlDeserializer;
import us.fatehi.utility.ioresource.FileInputResource;

class DatabasePluginYamlDeserializerTest {

  private final DatabasePluginYamlDeserializer deserializer = new DatabasePluginYamlDeserializer();

  @Test
  void fallsBackToUnknownOnConflictingLimit(@TempDir final Path tempDirectory) throws IOException {
    final String yaml =
        """
        database-connector:
          database-server-type:
            server: unit
            name: Unit DB
          url-template: "jdbc:unit:${database}"
          additional-options:
            - name: setting
              type: string
              default: value
          limit:
            include-schemas: "A"
            exclude-schemas: "B"
        """;

    final Path yamlFile = yamlFile(tempDirectory, yaml);
    final DatabaseConnectorDefinition definition =
        deserializer.parse(new FileInputResource(yamlFile));

    assertThat(definition.databaseServerType().server(), is(nullValue()));
  }

  @Test
  void fallsBackToUnknownOnUnknownField(@TempDir final Path tempDirectory) throws IOException {
    final String yaml =
        """
        database-connector:
          database-server-type:
            server: unit
            name: Unit DB
          url-template: "jdbc:unit:${database}"
          unexpected: true
          additional-options:
            - name: setting
              type: String
              default: value
        """;

    final Path yamlFile = yamlFile(tempDirectory, yaml);
    final DatabaseConnectorDefinition definition =
        deserializer.parse(new FileInputResource(yamlFile));

    assertThat(definition.databaseServerType().server(), is(nullValue()));
  }

  @Test
  void parsesValidYaml(@TempDir final Path tempDirectory) throws IOException {
    final String yaml =
        """
         database-connector:
           database-server-type:
             server: unit-test
             name: Unit Test DB
           url-template: "jdbc:unit://${host}:${port}/${database}"
           allowed-driver-properties:
             - setting
           standard-options:
             port:
               default: 1234
           additional-options:
             - name: setting
               type: string
               default: value
               help:
                 - Help!
           schema-retrieval:
             supports-catalogs: null
             supports-schemas: true
           limit:
             exclude-schemas: "INFORMATION_SCHEMA"
        """;

    final Path yamlFile = yamlFile(tempDirectory, yaml);
    final DatabaseConnectorDefinition definition =
        deserializer.parse(new FileInputResource(yamlFile));

    assertThat(definition.databaseServerType().server(), is("unit-test"));
    assertThat(definition.databaseServerType().name(), is("Unit Test DB"));
    assertThat(definition.urlTemplate(), is("jdbc:unit://${host}:${port}/${database}"));

    assertThat(definition.standardOptions().port().stringDefault(), is("1234"));

    final AdditionalOptionDefinition additionalOption = definition.additionalOptions().get(0);
    assertThat(additionalOption.name(), is("setting"));
    assertThat(additionalOption.type(), is(CommandlineOptionType.STRING));
    assertThat(additionalOption.defaultValue(), is("value"));
    assertThat(additionalOption.stringDefault(), is("value"));

    assertThat(definition.schemaRetrieval().supportsCatalogs(), is(nullValue()));
    assertThat(definition.schemaRetrieval().supportsSchemas(), is(Boolean.TRUE));
  }

  private Path yamlFile(final Path tempDirectory, final String yaml) throws IOException {
    final Path yamlFilePath = tempDirectory.resolve("plugin.yaml");
    Files.writeString(yamlFilePath, yaml);
    return yamlFilePath;
  }
}
