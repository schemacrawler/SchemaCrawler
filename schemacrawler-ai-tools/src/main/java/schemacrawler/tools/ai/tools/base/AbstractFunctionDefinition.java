/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.base;

import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static tools.jackson.databind.util.NamingStrategyImpls.SNAKE_CASE;

import com.fasterxml.jackson.annotation.JsonIgnore;
import schemacrawler.tools.ai.jsonschema.McpJsonSchemaUtility;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionParameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

public abstract class AbstractFunctionDefinition<P extends FunctionParameters>
    implements FunctionDefinition<P> {

  private JsonNode definition;

  @JsonIgnore
  @Override
  public abstract String getDescription();

  @JsonIgnore
  @Override
  public final String getName() {
    final String functionNameFromClass =
        this.getClass().getSimpleName().replace("FunctionDefinition", "");
    return SNAKE_CASE.translate(functionNameFromClass);
  }

  @Override
  public boolean isIdempotent() {
    return true;
  }

  @Override
  public boolean requiresConnection() {
    return false;
  }

  @Override
  public JsonNode toJson() {
    if (definition == null) {
      definition = buildDefinition();
    }
    return definition;
  }

  @Override
  public String toString() {
    if (definition == null) {
      definition = buildDefinition();
    }
    return definition.toPrettyString();
  }

  @Override
  public final boolean usesConnection() {
    return newExecutor().usesConnection();
  }

  private JsonNode buildDefinition() {
    final ObjectNode objectNode = mapper.createObjectNode();

    objectNode.put("name", getName());
    objectNode.put("title", getTitle());
    objectNode.put("description", getDescription());

    final Class<P> parametersClass = getParametersClass();
    final JsonNode parametersSchemaNode = McpJsonSchemaUtility.generateJsonSchema(parametersClass);
    objectNode.set("inputSchema", parametersSchemaNode);

    return objectNode;
  }
}
