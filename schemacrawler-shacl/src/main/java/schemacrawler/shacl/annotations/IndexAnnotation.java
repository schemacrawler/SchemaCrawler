/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.Index;

/** Annotations of an index. */
public enum IndexAnnotation implements ShaclAnnotation<Index> {
  indexType(index -> index.getIndexType().name());

  private final Function<Index, Object> extractor;

  IndexAnnotation() {
    this(null);
  }

  IndexAnnotation(final Function<Index, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Index, Object> extractor() {
    return extractor;
  }
}
