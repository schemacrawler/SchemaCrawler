/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools;

import static us.fatehi.utility.Utility.requireNotBlank;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import schemacrawler.schemacrawler.exceptions.InternalRuntimeException;
import us.fatehi.registry.BasePluginRegistry;
import us.fatehi.utility.CollectionsUtility;
import us.fatehi.utility.property.PropertyName;
import us.fatehi.utility.readconfig.ReadConfig;
import us.fatehi.utility.readconfig.SystemConfigBuilder;
import us.fatehi.utility.string.StringFormat;

/** Registry for function definitions. */
public final class FunctionDefinitionRegistry extends BasePluginRegistry {

  private static final Logger LOGGER = Logger.getLogger(FunctionDefinitionRegistry.class.getName());

  private static final String EXCLUDE_TOOLS = "SCHCRWLR_EXCLUDE_TOOLS";

  // Values are read each time, so that they can change
  private static final ReadConfig CONFIG =
      SystemConfigBuilder.builder().withSystemProperties().withEnvironmentVariables().build();

  private static FunctionDefinitionRegistry functionDefinitionRegistrySingleton;

  public static FunctionDefinitionRegistry getFunctionDefinitionRegistry() {
    if (functionDefinitionRegistrySingleton == null) {
      functionDefinitionRegistrySingleton = new FunctionDefinitionRegistry();
      functionDefinitionRegistrySingleton.log();
    }
    return functionDefinitionRegistrySingleton;
  }

  private static Map<String, FunctionDefinition<?>> loadFunctionDefinitionRegistry() {

    final Map<String, FunctionDefinition<?>> functionDefinitionRegistry = new HashMap<>();

    try {
      final ServiceLoader<FunctionDefinition> serviceLoader =
          ServiceLoader.load(
              FunctionDefinition.class, FunctionDefinitionRegistry.class.getClassLoader());
      for (final FunctionDefinition<?> functionDefinition : serviceLoader) {
        final String functionName = functionDefinition.getName();
        LOGGER.log(Level.FINE, new StringFormat("Loading function definition, %s", functionName));
        functionDefinitionRegistry.put(functionName, functionDefinition);
      }
    } catch (final Exception e) {
      throw new InternalRuntimeException("Could not load function definition registry", e);
    }

    LOGGER.log(
        Level.CONFIG,
        new StringFormat("Loaded %d function definitions", functionDefinitionRegistry.size()));

    return functionDefinitionRegistry;
  }

  private final Map<String, FunctionDefinition<?>> functionDefinitionRegistry;

  private FunctionDefinitionRegistry() {
    super("Function Definitions");
    functionDefinitionRegistry = loadFunctionDefinitionRegistry();
  }

  /** Function definitions that are not excluded, in order of name. */
  public Collection<FunctionDefinition<?>> getFunctionDefinitions() {
    return includedDefinitions().collect(Collectors.toList());
  }

  @Override
  public Collection<PropertyName> getRegisteredPlugins() {
    return includedDefinitions()
        .map(definition -> new PropertyName(definition.getName(), definition.getDescription()))
        .collect(Collectors.toList());
  }

  public boolean hasFunctionDefinition(final String functionName) {
    return includedDefinitions().anyMatch(definition -> definition.getName().equals(functionName));
  }

  public Optional<FunctionDefinition<?>> lookupFunctionDefinition(final String functionName) {
    requireNotBlank(functionName, "No function name provided");

    final Optional<FunctionDefinition<?>> functionDefinition =
        includedDefinitions()
            .filter(definition -> definition.getName().equals(functionName))
            .findFirst();
    if (functionDefinition.isEmpty()) {
      LOGGER.log(Level.INFO, new StringFormat("Function not found: %s", functionName));
    }
    return functionDefinition;
  }

  /** Function definitions that SCHCRWLR_EXCLUDE_TOOLS does not exclude, in order of name. */
  private Stream<FunctionDefinition<?>> includedDefinitions() {
    final Set<String> excludedTools =
        Set.of(CollectionsUtility.splitList(CONFIG.getStringValue(EXCLUDE_TOOLS, "")));
    return functionDefinitionRegistry.values().stream()
        .filter(definition -> !excludedTools.contains(definition.getName()))
        .sorted(Comparator.<FunctionDefinition<?>, String>comparing(FunctionDefinition::getName));
  }
}
