/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

public record AllTypesParameters(
    int integerValue,
    double numberValue,
    String stringValue,
    boolean booleanValue,
    MyEnum enumValue,
    int[] integerArray,
    MyEnum[] enumArray) {

  public enum MyEnum {
    A,
    B,
    C;
  }
}
