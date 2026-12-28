/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.jsonschema.DeserializationUtility;
import schemacrawler.tools.ai.jsonschema.McpJsonSchemaUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class AllTypesParametersTest {

  @Test
  public void testInputSchema_AllTypesParameters() throws Exception {
    final String schemaJson = McpJsonSchemaUtility.inputSchema(AllTypesParameters.class);

    final String expectedJson =
        new String(
            getClass()
                .getResourceAsStream("/expected-schema-all-types-parameters.json")
                .readAllBytes(),
            StandardCharsets.UTF_8);

    final ObjectMapper mapper = new ObjectMapper();
    final JsonNode expected = mapper.readTree(expectedJson);
    final JsonNode actual = mapper.readTree(schemaJson);

    assertThat(actual, is(expected));
  }

  @Test
  public void testInstantiateArguments_AllTypesParameters_fromJson() {
    final String args =
        """
        {
          "integerValue": 42,
          "numberValue": 3.1415,
          "stringValue": "hello",
          "booleanValue": true,
          "enumValue": "B",
          "integerArray": [1, 2, 3],
          "enumArray": ["A", "C"]
        }
        """;

    final AllTypesParameters params =
        DeserializationUtility.instantiateArguments(args, AllTypesParameters.class);

    assertThat(params, is(notNullValue()));
    assertThat(params.integerValue(), is(42));
    assertThat(params.numberValue(), closeTo(3.1415, 0.0000001));
    assertThat(params.stringValue(), is("hello"));
    assertThat(params.booleanValue(), is(true));
    assertThat(params.enumValue(), is(AllTypesParameters.MyEnum.B));
    assertThat(params.integerArray(), is(new int[] {1, 2, 3}));
    assertThat(
        params.enumArray(),
        is(
            new AllTypesParameters.MyEnum[] {
              AllTypesParameters.MyEnum.A, AllTypesParameters.MyEnum.C
            }));
  }
}
