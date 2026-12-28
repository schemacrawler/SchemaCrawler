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

import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.jsonschema.DeserializationUtility;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class DeserializationUtilityTest {

  private static final ObjectMapper mapper = new ObjectMapper();

  @Test
  public void testDeserialize_null_returnsEmptyObject() {
    final JsonNode node = DeserializationUtility.toJsonObject(null);
    assertThat("Should never return null", node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat("Null input should yield empty object", node, is(mapper.createObjectNode()));
  }

  @Test
  public void testDeserialize_blank_returnsEmptyObject() {
    final JsonNode node = DeserializationUtility.toJsonObject("   \n\t");
    assertThat(node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat("Blank input should yield empty object", node, is(mapper.createObjectNode()));
  }

  @Test
  public void testDeserialize_validObject_returnsObject() {
    final String json = "{\n  \"name\": \"alpha\",\n  \"value\": 42\n}";
    final JsonNode node = DeserializationUtility.toJsonObject(json);
    assertThat(node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat(node.path("name").asString(), is("alpha"));
    assertThat(node.path("value").asInt(), is(42));
  }

  @Test
  public void testDeserialize_array_returnsEmptyObject() {
    final JsonNode node = DeserializationUtility.toJsonObject("[1,2,3]");
    assertThat(node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat("Array input should yield empty object", node.size(), is(0));
  }

  @Test
  public void testDeserialize_primitive_returnsEmptyObject() {
    final JsonNode node = DeserializationUtility.toJsonObject("123");
    assertThat(node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat("Primitive input should yield empty object", node.size(), is(0));
  }

  @Test
  public void testDeserialize_malformed_returnsEmptyObject() {
    final JsonNode node = DeserializationUtility.toJsonObject("{");
    assertThat(node, is(notNullValue()));
    assertThat(node.isObject(), is(true));
    assertThat("Malformed input should yield empty object", node.size(), is(0));
  }
}
