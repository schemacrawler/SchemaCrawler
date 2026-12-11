/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.ForeignKey;

/** Annotations of a foreign key. The link to the referenced column has no extractor. */
public enum ForeignKeyAnnotation implements ShaclAnnotation<ForeignKey> {
  references(),
  updateRule(foreignKey -> known(foreignKey.getUpdateRule())),
  deleteRule(foreignKey -> known(foreignKey.getDeleteRule())),
  deferrability(foreignKey -> known(foreignKey.getDeferrability()));

  private static String known(final Enum<?> value) {
    return value == null || "unknown".equals(value.name()) ? null : value.toString();
  }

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
