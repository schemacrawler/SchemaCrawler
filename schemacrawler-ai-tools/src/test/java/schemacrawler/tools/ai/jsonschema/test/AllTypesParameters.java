/*
 * MCP JSON Schema
 * Copyright (c) 2025-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: CC-BY-NC-4.0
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
