/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.test;

import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.util.List;
import java.util.function.Supplier;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.FunctionParameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Function definition for tests. It hands out the given executors in turn, and keeps handing out
 * the last one.
 */
final class StubFunctionDefinition<P extends FunctionParameters> implements FunctionDefinition<P> {

  private final Class<P> parametersClass;
  private final Supplier<P> defaults;
  private final List<StubFunctionExecutor<P>> executors;
  private int executorCount;
  private boolean requiresConnection;
  private String[] requiredArguments = {};

  @SafeVarargs
  StubFunctionDefinition(
      final Class<P> parametersClass,
      final Supplier<P> defaults,
      final StubFunctionExecutor<P>... executors) {
    this.parametersClass = parametersClass;
    this.defaults = defaults;
    this.executors = List.of(executors);
  }

  @Override
  public String getDescription() {
    return "A function for tests";
  }

  @Override
  public String getName() {
    return "test-function";
  }

  @Override
  public Class<P> getParametersClass() {
    return parametersClass;
  }

  @Override
  public String getTitle() {
    return "Test function";
  }

  @Override
  public boolean isIdempotent() {
    return true;
  }

  @Override
  public FunctionExecutor<P> newExecutor() {
    final int next = Math.min(executorCount++, executors.size() - 1);
    return executors.get(next);
  }

  @Override
  public P newParameters() {
    return defaults.get();
  }

  @Override
  public boolean requiresConnection() {
    return requiresConnection;
  }

  StubFunctionDefinition<P> requiringArguments(final String... argumentNames) {
    requiredArguments = argumentNames.clone();
    return this;
  }

  StubFunctionDefinition<P> requiringConnection() {
    requiresConnection = true;
    return this;
  }

  @Override
  public JsonNode toJson() {
    final ObjectNode definitionNode = mapper.createObjectNode();
    final ObjectNode inputSchema = definitionNode.putObject("inputSchema");
    final ArrayNode required = inputSchema.putArray("required");
    for (final String argumentName : requiredArguments) {
      required.add(argumentName);
    }
    return definitionNode;
  }

  @Override
  public boolean usesConnection() {
    return executors.stream().anyMatch(StubFunctionExecutor::usesConnection);
  }
}
