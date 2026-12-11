/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.TableConstraint;

/** Annotations of a CHECK constraint. */
public enum CheckConstraintAnnotation implements ShaclAnnotation<TableConstraint> {
  checkDefinition(constraint -> constraint.hasDefinition() ? constraint.getDefinition() : null);

  private final Function<TableConstraint, Object> extractor;

  CheckConstraintAnnotation() {
    this(null);
  }

  CheckConstraintAnnotation(final Function<TableConstraint, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<TableConstraint, Object> extractor() {
    return extractor;
  }
}
