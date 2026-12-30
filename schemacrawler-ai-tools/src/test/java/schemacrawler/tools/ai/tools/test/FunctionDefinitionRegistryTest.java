/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.test;

import static java.util.stream.Collectors.toList;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.functions.AboutDatabaseFunctionDefinition;
import schemacrawler.tools.ai.functions.DescribeErRelationshipsFunctionDefinition;
import schemacrawler.tools.ai.functions.DescribeRoutinesFunctionDefinition;
import schemacrawler.tools.ai.functions.DescribeTablesFunctionDefinition;
import schemacrawler.tools.ai.functions.DetectClustersFunctionDefinition;
import schemacrawler.tools.ai.functions.DiagramFunctionDefinition;
import schemacrawler.tools.ai.functions.LintFunctionDefinition;
import schemacrawler.tools.ai.functions.ListFunctionDefinition;
import schemacrawler.tools.ai.functions.ListMembersOfTablesFunctionDefinition;
import schemacrawler.tools.ai.functions.TableImportanceFunctionDefinition;
import schemacrawler.tools.ai.functions.TablePathFunctionDefinition;
import schemacrawler.tools.ai.functions.TableSampleFunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionDefinitionRegistry;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.test.utility.extensions.WithSystemProperty;
import us.fatehi.utility.property.PropertyName;

public class FunctionDefinitionRegistryTest {

  private static final int NUM_FUNCTIONS = 12;

  @Test
  public void name() {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();
    assertThat(registry.getName(), is("Function Definitions"));
  }

  @Test
  public void registeredPlugins() {

    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();
    final Collection<PropertyName> functionDefinitions = registry.getRegisteredPlugins();

    assertThat(functionDefinitions, hasSize(NUM_FUNCTIONS));

    final List<String> names =
        functionDefinitions.stream().map(PropertyName::getName).collect(toList());
    assertThat(
        names,
        containsInAnyOrder(
            "about_database",
            "describe_er_relationships",
            "describe_tables",
            "describe_routines",
            "lint",
            "list",
            "list_members_of_tables",
            "diagram",
            "table_sample",
            "table_importance",
            "detect_clusters",
            "table_path"));
  }

  @Test
  public void testCommandPlugin() throws Exception {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();
    final Collection<FunctionDefinition<?>> functions = registry.getFunctionDefinitions();
    assertThat(functions, hasSize(NUM_FUNCTIONS));
    assertThat(
        functions.stream()
            .map(function -> function.getClass().getSimpleName())
            .collect(Collectors.toList()),
        containsInAnyOrder(
            AboutDatabaseFunctionDefinition.class.getSimpleName(),
            DescribeTablesFunctionDefinition.class.getSimpleName(),
            DescribeErRelationshipsFunctionDefinition.class.getSimpleName(),
            DescribeRoutinesFunctionDefinition.class.getSimpleName(),
            LintFunctionDefinition.class.getSimpleName(),
            ListFunctionDefinition.class.getSimpleName(),
            ListMembersOfTablesFunctionDefinition.class.getSimpleName(),
            DiagramFunctionDefinition.class.getSimpleName(),
            TableSampleFunctionDefinition.class.getSimpleName(),
            TableImportanceFunctionDefinition.class.getSimpleName(),
            DetectClustersFunctionDefinition.class.getSimpleName(),
            TablePathFunctionDefinition.class.getSimpleName()));
  }

  @Test
  public void testGetName() {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();
    assertThat(registry.getName(), is("Function Definitions"));
  }

  @Test
  public void testHasFunctionDefinition() {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();

    // Test with a function name that should exist
    // Note: This is a placeholder test. In a real scenario, you would need to know
    // the actual function names that should exist in the registry.
    final Collection<PropertyName> functionDefinitions = registry.getRegisteredPlugins();
    if (!functionDefinitions.isEmpty()) {
      final String functionName = functionDefinitions.iterator().next().getName();
      assertThat(registry.hasFunctionDefinition(functionName), is(true));
    }

    // Test with a function name that should not exist
    assertThat(registry.hasFunctionDefinition("non-existent-function"), is(false));
  }

  @Test
  @CaptureLogs
  public void testLookupFunctionDefinition(final CapturedLogs logs) {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();

    // Test with a function name that should exist
    // Note: This is a placeholder test. In a real scenario, you would need to know
    // the actual function names that should exist in the registry.
    final Collection<PropertyName> functionDefinitions = registry.getRegisteredPlugins();
    if (!functionDefinitions.isEmpty()) {
      final String functionName = functionDefinitions.iterator().next().getName();
      final Optional<FunctionDefinition<?>> functionDefinition =
          registry.lookupFunctionDefinition(functionName);
      assertThat(functionDefinition.isPresent(), is(true));
      assertThat(functionDefinition.get().getName(), is(functionName));
    }

    // Test with a function name that should not exist
    final Optional<FunctionDefinition<?>> nonExistentFunction =
        registry.lookupFunctionDefinition("non-existent-function");
    assertThat(nonExistentFunction.isPresent(), is(false));
    assertThat(logs.contains(Level.INFO, "Function not found: non-existent-function"), is(true));
  }

  @Test
  @WithSystemProperty(key = "SCHCRWLR_EXCLUDE_TOOLS", value = " lint , ,list ")
  public void excludedTools() {
    final FunctionDefinitionRegistry registry =
        FunctionDefinitionRegistry.getFunctionDefinitionRegistry();

    for (final String excludedTool : new String[] {"lint", "list"}) {
      assertThat(registry.hasFunctionDefinition(excludedTool), is(false));
      assertThat(registry.lookupFunctionDefinition(excludedTool).isPresent(), is(false));
    }
  }
}
