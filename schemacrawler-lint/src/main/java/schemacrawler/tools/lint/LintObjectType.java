/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.lint;

/**
 * The type of object that a lint is about.
 *
 * @deprecated Use {@link schemacrawler.schema.ConceptualObjectType}.
 */
@Deprecated(since = "18.1.1", forRemoval = true)
public enum LintObjectType {
  @Deprecated(since = "18.1.1", forRemoval = true)
  unknown,
  @Deprecated(since = "18.1.1", forRemoval = true)
  catalog,
  @Deprecated(since = "18.1.1", forRemoval = true)
  table;
}
