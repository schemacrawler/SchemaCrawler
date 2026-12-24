/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter;

import java.net.URI;
import schemacrawler.schema.ConceptualObjectType;

public record DatabaseObjectDescription(
    ConceptualObjectType objectType,
    String completeType,
    String schemaName,
    String name,
    String fullName,
    String description,
    String intro,
    URI resource) {

  public DatabaseObjectDescription() {
    this(null, null, null, null, null, null, null, null);
  }

  /** Type text for output. */
  public static String typeName(final ConceptualObjectType objectType) {
    return objectType == null ? "unknown" : objectType.name();
  }

  public String typeName() {
    return typeName(objectType);
  }
}
