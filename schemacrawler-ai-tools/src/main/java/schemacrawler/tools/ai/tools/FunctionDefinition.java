/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools;

import tools.jackson.databind.JsonNode;
import us.fatehi.utility.property.PropertyName;

public interface FunctionDefinition<P extends FunctionParameters> {

  String getDescription();

  default PropertyName getFunctionName() {
    return new PropertyName(getName(), getDescription());
  }

  String getName();

  Class<P> getParametersClass();

  String getTitle();

  boolean isIdempotent();

  FunctionExecutor<P> newExecutor();

  P newParameters();

  /**
   * Whether the function cannot run without a database connection. A function that uses a
   * connection, but does not require one, runs without it.
   *
   * @return True if a live database connection is needed
   */
  boolean requiresConnection();

  JsonNode toJson();

  boolean usesConnection();
}
