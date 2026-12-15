/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import java.util.function.Function;
import schemacrawler.schema.ForeignKey;

/** Annotations of a foreign key. The link to the referenced column has no extractor. */
public enum ForeignKeyAnnotation implements SemanticAnnotation<ForeignKey> {
  references(),
  updateRule(foreignKey -> SemanticAnnotation.knownValue(foreignKey.getUpdateRule())),
  deleteRule(foreignKey -> SemanticAnnotation.knownValue(foreignKey.getDeleteRule())),
  deferrability(foreignKey -> SemanticAnnotation.knownValue(foreignKey.getDeferrability()));

  private final Function<ForeignKey, Object> extractor;

  ForeignKeyAnnotation() {
    this(null);
  }

  ForeignKeyAnnotation(final Function<ForeignKey, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<ForeignKey, Object> extractor() {
    return extractor;
  }
}
