/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.tools;

import java.util.function.Supplier;

public sealed interface FunctionReturn extends Supplier<String>
    permits NoResultsFunctionReturn,
        TextFunctionReturn,
        JsonFunctionReturn,
        ExceptionFunctionReturn {

  FunctionReturnMetadata getMetadata();

  String getSummary();
}
