/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;

/**
 * Annotations of keys and their key-column nodes. All of them are links to other nodes, so none has
 * an extractor.
 */
public enum KeyAnnotation implements ShaclAnnotation<Object> {
  keyColumn(),
  ordinal(),
  column();

  private final Function<Object, Object> extractor;

  KeyAnnotation() {
    this(null);
  }

  KeyAnnotation(final Function<Object, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Object, Object> extractor() {
    return extractor;
  }
}
