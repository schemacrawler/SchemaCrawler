/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.functions;

import schemacrawler.tools.ai.tools.NoParameters;
import schemacrawler.tools.ai.tools.base.AbstractFunctionDefinition;

public final class AboutDatabaseFunctionDefinition
    extends AbstractFunctionDefinition<NoParameters> {

  @Override
  public String getDescription() {
    return """
       Start here. Provides database environment and server configuration metadata,
       including engine type and version, collation, encoding, parameters,
       capabilities, and platform details. Also reports the database product and
       server fingerprint. May also list the most used terms in object names, to
       help build name patterns for `list` and `list_members_of_tables`.
       Returns JSON data.
    """
        .stripIndent()
        .replace("\n", " ")
        .trim();
  }

  @Override
  public Class<NoParameters> getParametersClass() {
    return NoParameters.class;
  }

  @Override
  public String getTitle() {
    return "Show database server information";
  }

  @Override
  public AboutDatabaseFunctionExecutor newExecutor() {
    return new AboutDatabaseFunctionExecutor(getFunctionName());
  }

  @Override
  public NoParameters newParameters() {
    return new NoParameters();
  }
}
