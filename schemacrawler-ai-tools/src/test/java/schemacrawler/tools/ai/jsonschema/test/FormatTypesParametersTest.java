package schemacrawler.tools.ai.jsonschema.test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.jsonschema.McpJsonSchemaUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class FormatTypesParametersTest {

  @Test
  public void testInputSchema_FormatTypesParameters() throws Exception {
    final String schemaJson = McpJsonSchemaUtility.inputSchema(FormatTypesParameters.class);

    final String expectedJson =
        new String(
            getClass()
                .getResourceAsStream("/expected-schema-format-types-parameters.json")
                .readAllBytes(),
            StandardCharsets.UTF_8);

    final ObjectMapper mapper = new ObjectMapper();
    final JsonNode expected = mapper.readTree(expectedJson);
    final JsonNode actual = mapper.readTree(schemaJson);

    assertEquals(expected, actual);
  }
}
