/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.exceptions.InternalRuntimeException;
import schemacrawler.test.utility.crawl.LightCatalogUtility;
import schemacrawler.tools.ai.tools.FunctionCallback;
import schemacrawler.tools.ai.tools.FunctionParameters;
import schemacrawler.tools.ai.tools.FunctionReturn;
import schemacrawler.tools.ai.tools.TextFunctionReturn;
import tools.jackson.databind.JsonNode;
import us.fatehi.test.utility.TestObjectUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;

public class FunctionCallbackTest {

  public static record TestParameters(String param1) implements FunctionParameters {
    public TestParameters() {
      this(null);
    }
  }

  public enum Mode {
    FIRST
  }

  public static record StructuredParameters(
      String camelCase, int count, Mode mode, List<Map<String, Object>> details)
      implements FunctionParameters {}

  private DatabaseConnectionSource connectionSource;
  private Catalog catalog;
  private ERModel erModel;
  private ImportanceModel importanceModel;

  @BeforeEach
  public void setupCatalog() {
    connectionSource = DatabaseConnectionSources.fromConnection(TestObjectUtility.mockConnection());
    catalog = LightCatalogUtility.lightCatalog();
    erModel = TestObjectUtility.makeTestObject(ERModel.class);
    importanceModel = TestObjectUtility.makeTestObject(ImportanceModel.class);
  }

  @Test
  public void testConstructor() {
    assertThat(callback(definition()), is(notNullValue()));
  }

  @Test
  public void testConstructorWithNullDefinition() {
    assertThrows(
        NullPointerException.class,
        () -> new FunctionCallback<>(null, catalog, erModel, importanceModel));
  }

  @Test
  public void testConstructorWithNullModels() {
    final StubFunctionDefinition<TestParameters> definition = definition();
    assertThrows(
        NullPointerException.class,
        () -> new FunctionCallback<>(definition, null, erModel, importanceModel));
    assertThrows(
        NullPointerException.class,
        () -> new FunctionCallback<>(definition, catalog, null, importanceModel));
    assertThrows(
        NullPointerException.class,
        () -> new FunctionCallback<>(definition, catalog, erModel, null));
  }

  @Test
  public void testExecute() throws Exception {
    final FunctionReturn expectedReturn = new TextFunctionReturn("result");
    final StubFunctionExecutor<TestParameters> executor =
        new StubFunctionExecutor<>(true, () -> expectedReturn);

    final FunctionReturn actualReturn =
        callback(definition(executor))
            .execute(mapper.readTree("{\"param1\": \"value1\"}"), connectionSource);

    assertThat(actualReturn, is(expectedReturn));
    assertThat(executor.configured(), is(List.of(new TestParameters("value1"))));
    assertThat(executor.initializeCount(), is(1));
    assertThat(executor.getCatalog(), is(catalog));
    assertThat(executor.getERModel(), is(erModel));
    assertThat(executor.getConnectionSource(), is(connectionSource));
  }

  @Test
  public void testExecuteCheckedException() {
    // Throw a checked exception from call()
    final StubFunctionExecutor<TestParameters> executor =
        new StubFunctionExecutor<>(
            false,
            () -> {
              throw new Exception("checked exception");
            });
    final FunctionCallback<TestParameters> callback = callback(definition(executor));

    final Exception exception =
        assertThrows(
            InternalRuntimeException.class,
            () -> callback.execute(mapper.createObjectNode(), connectionSource));
    assertThat(exception.getMessage(), containsString("Exception executing"));
    assertThat(exception.getMessage(), containsString("test-function"));
  }

  @Test
  public void testExecuteNoConnection() {
    final StubFunctionExecutor<TestParameters> executor = new StubFunctionExecutor<>();

    callback(definition(executor)).execute(mapper.createObjectNode(), connectionSource);

    assertThat(executor.configured(), hasSize(1));
    assertThat(executor.initializeCount(), is(1));
    assertThat(executor.hasConnectionSource(), is(false));
  }

  @Test
  public void testExecuteWithException() {
    final StubFunctionExecutor<TestParameters> executor =
        new StubFunctionExecutor<>(
            false,
            () -> {
              throw new RuntimeException("test error");
            });
    final FunctionCallback<TestParameters> callback = callback(definition(executor));

    final RuntimeException exception =
        assertThrows(
            RuntimeException.class,
            () -> callback.execute(mapper.createObjectNode(), connectionSource));
    assertThat(exception.getMessage(), is("test error"));
  }

  @Test
  public void testExecuteWithNullConnection() {
    final StubFunctionExecutor<TestParameters> executor =
        new StubFunctionExecutor<>(true, () -> new TextFunctionReturn("ok"));

    callback(definition(executor)).execute(mapper.createObjectNode(), null);

    assertThat(executor.hasConnectionSource(), is(false));
  }

  @Test
  public void testExecuteWithoutRequiredConnection() {
    final FunctionCallback<TestParameters> callback = callback(definition().requiringConnection());

    assertThrows(
        IllegalArgumentException.class, () -> callback.execute(mapper.createObjectNode(), null));
  }

  @Test
  public void testExecuteWithoutRequiredArgument() {
    final StubFunctionExecutor<TestParameters> executor = new StubFunctionExecutor<>();
    final FunctionCallback<TestParameters> callback =
        callback(definition(executor).requiringArguments("param1"));

    final IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> callback.execute(mapper.createObjectNode(), null));
    assertThat(exception.getMessage(), containsString("param1"));
    assertThat(executor.initializeCount(), is(0));
  }

  @Test
  public void testGetFunctionName() {
    assertThat(callback(definition()).getFunctionName().getName(), is("test-function"));
  }

  @Test
  public void testInstantiateArgumentsFailure() {
    final StubFunctionExecutor<TestParameters> executor =
        new StubFunctionExecutor<>(
            false,
            () -> {
              throw new AssertionError("Should not be called");
            });
    final FunctionCallback<TestParameters> callback = callback(definition(executor));

    final IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                callback.execute(
                    mapper.readTree("{\"param1\": {\"invalid\": true}}"), connectionSource));
    assertThat(exception.getMessage(), containsString("test-function"));
  }

  @Test
  public void testToCallObject() {
    final FunctionCallback<TestParameters> callback = callback(definition());

    final JsonNode arguments = mapper.readTree("{\"param1\": \"value1\"}");
    final JsonNode node = callback.toCallObject(arguments);
    assertThat(node.get("name").asString(), is("test-function"));
    assertThat(node.get("arguments").get("param1").asString(), is("value1"));

    final JsonNode nodeBlank = callback.toCallObject(null);
    assertThat(nodeBlank.get("arguments").isEmpty(), is(true));
  }

  @Test
  public void structuredBindingUsesSnakeCaseAndPreservesArguments() throws Exception {
    final StubFunctionExecutor<StructuredParameters> executor = new StubFunctionExecutor<>();
    final StructuredParameters defaults =
        new StructuredParameters("default", 7, Mode.FIRST, List.of());
    final FunctionCallback<StructuredParameters> callback =
        callback(
            new StubFunctionDefinition<>(StructuredParameters.class, () -> defaults, executor));
    final List<JsonNode> inputs =
        List.of(
            mapper.readTree(
                """
                {"camel_case":"value","count":"2","mode":"first",
                 "details":[{"nested":{"values":[1,null,true]},"empty":""}]}
                """),
            mapper.readTree("{\"count\":null}"));
    for (final JsonNode arguments : inputs) {
      final JsonNode before = arguments.deepCopy();
      callback.execute(arguments, connectionSource);
      assertThat(arguments, is(before));
      assertThat(callback.toCallObject(arguments).get("arguments"), is(before));
    }
    for (final String unusable :
        List.of(
            "{\"camelCase\":\"unsupported\"}",
            "{\"unknown_field\":true}",
            "{\"count\":{\"invalid\":true}}",
            "{\"mode\":\"no_such_mode\"}")) {
      assertThrows(
          IllegalArgumentException.class,
          () -> callback.execute(mapper.readTree(unusable), connectionSource),
          unusable);
    }
    final List<StructuredParameters> configured = executor.configured();
    assertThat(configured, hasSize(inputs.size()));
    final StructuredParameters valid = configured.get(0);
    assertThat(valid.camelCase(), is("value"));
    assertThat(valid.count(), is(2));
    assertThat(valid.mode(), is(Mode.FIRST));
    assertThat(valid.details().get(0).get("empty"), is(""));
    assertThat(
        mapper.valueToTree(valid.details().get(0).get("nested")),
        is(inputs.get(0).get("details").get(0).get("nested")));
    assertThat(configured.get(1), is(new StructuredParameters(null, 0, null, null)));
  }

  @Test
  public void repeatedExecutionAndFailureLoggingDoNotMutateArguments() throws Exception {
    final StubFunctionExecutor<StructuredParameters> first = new StubFunctionExecutor<>();
    final StubFunctionExecutor<StructuredParameters> second =
        new StubFunctionExecutor<>(
            false,
            () -> {
              throw new IllegalStateException("execution failure");
            });
    final FunctionCallback<StructuredParameters> callback =
        callback(
            new StubFunctionDefinition<>(
                StructuredParameters.class,
                () -> new StructuredParameters(null, 0, null, null),
                first,
                second));
    final JsonNode arguments =
        mapper.readTree("{\"details\":[{\"nested\":{\"values\":[1,null,true]}}]}");
    final JsonNode before = arguments.deepCopy();
    final Logger logger = Logger.getLogger(FunctionCallback.class.getCanonicalName());
    final Level originalLevel = logger.getLevel();
    logger.setLevel(Level.FINER);
    try {
      assertThat(callback.toCallObject(arguments).get("arguments"), is(before));
      callback.execute(arguments, connectionSource);
      assertThat(arguments, is(before));
      assertThrows(
          IllegalStateException.class, () -> callback.execute(arguments, connectionSource));
      assertThat(arguments, is(before));
      assertThat(first.initializeCount(), is(1));
      assertThat(second.initializeCount(), is(1));
    } finally {
      logger.setLevel(originalLevel);
    }
  }

  @Test
  public void testToString() {
    assertThat(callback(definition()).toString(), containsString("\"name\" : \"test-function\""));
  }

  private <P extends FunctionParameters> FunctionCallback<P> callback(
      final StubFunctionDefinition<P> definition) {
    return new FunctionCallback<>(definition, catalog, erModel, importanceModel);
  }

  private StubFunctionDefinition<TestParameters> definition() {
    return definition(new StubFunctionExecutor<>());
  }

  private StubFunctionDefinition<TestParameters> definition(
      final StubFunctionExecutor<TestParameters> executor) {
    return new StubFunctionDefinition<>(TestParameters.class, TestParameters::new, executor);
  }
}
