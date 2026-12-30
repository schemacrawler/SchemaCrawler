/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.FunctionParameters;
import schemacrawler.tools.ai.tools.FunctionReturn;
import schemacrawler.tools.ai.tools.TextFunctionReturn;
import schemacrawler.tools.state.AbstractExecutionState;
import us.fatehi.utility.property.PropertyName;

/** Function executor for tests, which records how it was called. */
final class StubFunctionExecutor<P extends FunctionParameters> extends AbstractExecutionState
    implements FunctionExecutor<P> {

  private final boolean usesConnection;
  private final Callable<FunctionReturn> result;
  private final List<P> configured = new ArrayList<>();
  private int initializeCount;

  StubFunctionExecutor() {
    this(false, () -> new TextFunctionReturn("ok"));
  }

  StubFunctionExecutor(final boolean usesConnection, final Callable<FunctionReturn> result) {
    this.usesConnection = usesConnection;
    this.result = result;
  }

  @Override
  public FunctionReturn call() throws Exception {
    return result.call();
  }

  @Override
  public void configure(final P parameters) {
    configured.add(parameters);
  }

  /** Parameters from each call to configure. */
  List<P> configured() {
    return configured;
  }

  @Override
  public PropertyName getCommandName() {
    return new PropertyName("test-function");
  }

  @Override
  public P getCommandOptions() {
    return configured.isEmpty() ? null : configured.get(configured.size() - 1);
  }

  @Override
  public void initialize() {
    initializeCount++;
  }

  int initializeCount() {
    return initializeCount;
  }

  @Override
  public void setImportanceModel(final ImportanceModel importanceModel) {
    // Not recorded
  }

  @Override
  public boolean usesConnection() {
    return usesConnection;
  }
}
