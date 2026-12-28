/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.jsonschema.DeserializationUtility;
import schemacrawler.tools.ai.jsonschema.McpJsonSchemaUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class JsonSchemaTest {

  @Test
  public void testInputSchemaSimpleParameters() throws Exception {
    // Get schema via inputSchema (compact string)
    final String schemaJson = McpJsonSchemaUtility.inputSchema(SampleParameters.class);

    // Load expected (pretty-printed) JSON
    final String expectedJson =
        new String(
            getClass()
                .getResourceAsStream("/expected-schema-simple-parameters.json")
                .readAllBytes(),
            StandardCharsets.UTF_8);

    // Compare as JSON structures so formatting/ whitespace differences don't matter
    final ObjectMapper mapper = new ObjectMapper();
    final JsonNode expected = mapper.readTree(expectedJson);
    final JsonNode actual = mapper.readTree(schemaJson);

    assertThat(actual, is(expected));
  }

  @Test
  public void testInstantiateArguments_blankString() {
    final SampleParameters params =
        DeserializationUtility.instantiateArguments("", SampleParameters.class);

    // For blank input, we expect an object instantiated from an empty JSON object.
    // Fields not provided should be null unless defaults are applied by the mapper.
    assertThat(params, is(nullValue()));
  }

  @Test
  public void testInstantiateArguments_malformedJson() {
    final SampleParameters params =
        DeserializationUtility.instantiateArguments("{", SampleParameters.class);

    // Malformed JSON should be handled gracefully and return null
    assertThat(params, is(nullValue()));
  }

  @Test
  public void testInstantiateArguments_null() {
    final SampleParameters params =
        DeserializationUtility.instantiateArguments(null, SampleParameters.class);

    // For blank input, we expect an object instantiated from an empty JSON object.
    // Fields not provided should be null unless defaults are applied by the mapper.
    assertThat(params, is(nullValue()));
  }

  @Test
  public void testInstantiateArguments_validJson() {
    final String args =
        """
        {
          "dependant-object-type": "COLUMNS",
          "table-name": "my_table"
        }
        """;

    final SampleParameters params =
        DeserializationUtility.instantiateArguments(args, SampleParameters.class);

    assertThat(params, is(notNullValue()));
    assertThat(params.dependantObjectType(), is(SampleParameters.DependantObjectType.COLUMNS));
    assertThat(params.tableName(), is("my_table"));
  }

  @Test
  public void testSimpleParameters() throws Exception {
    final String schemaJson =
        McpJsonSchemaUtility.generateJsonSchema(SampleParameters.class).toPrettyString();

    final String expectedJson =
        new String(
            getClass()
                .getResourceAsStream("/expected-schema-simple-parameters.json")
                .readAllBytes(),
            StandardCharsets.UTF_8);

    // Compare as JSON structures so formatting/ whitespace differences don't matter
    final ObjectMapper mapper = new ObjectMapper();
    final JsonNode expected = mapper.readTree(expectedJson);
    final JsonNode actual = mapper.readTree(schemaJson);

    assertThat(actual, is(expected));
  }
}
