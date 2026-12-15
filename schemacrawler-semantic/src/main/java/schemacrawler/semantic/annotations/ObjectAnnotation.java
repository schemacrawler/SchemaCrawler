/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import java.util.function.Function;
import schemacrawler.schema.DatabaseObject;

/**
 * Annotations of every database object. The links (the parent, the identifiers and the object type)
 * have no extractor, since they need the Direct Mapping IRIs, the identifier adapter or the concept
 * scheme.
 */
public enum ObjectAnnotation implements SemanticAnnotation<DatabaseObject> {
  schema(object -> object.getSchema().getFullName()),
  parent(),
  parentIdentifier(),
  name(DatabaseObject::getName),
  fullName(DatabaseObject::getFullName),
  identifier(),
  objectType();

  private final Function<DatabaseObject, Object> extractor;

  ObjectAnnotation() {
    this(null);
  }

  ObjectAnnotation(final Function<DatabaseObject, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<DatabaseObject, Object> extractor() {
    return extractor;
  }
}
