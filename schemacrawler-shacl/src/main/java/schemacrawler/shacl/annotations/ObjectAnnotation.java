/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import static us.fatehi.utility.Utility.isBlank;

import java.util.function.Function;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.utility.MetaDataUtility;

/**
 * Annotations of every database object. The links (the parent and the identifiers) have no
 * extractor, since they need the Direct Mapping IRIs or the identifier adapter.
 */
public enum ObjectAnnotation implements ShaclAnnotation<DatabaseObject> {
  schema(object -> object.getSchema() == null ? null : object.getSchema().getFullName()),
  parent(),
  parentIdentifier(),
  name(DatabaseObject::getName),
  fullName(object -> isBlank(object.getName()) ? null : object.getFullName()),
  identifier(),
  simpleTypeName(ObjectAnnotation::simpleTypeName);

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

  private static Object simpleTypeName(final DatabaseObject object) {
    final String typeName;
    if (object instanceof final DependantObject<?> dependantObject) {
      typeName = MetaDataUtility.getSimpleDependantObjectType(dependantObject).name();
    } else {
      typeName = MetaDataUtility.getSimpleTypeName(object).name();
    }
    return "unknown".equals(typeName) ? null : typeName;
  }
}
