/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.model;

import java.util.Objects;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.DatabaseObject;
import us.fatehi.utility.UtilityMarker;

/** Creates stable graph identifiers for SchemaCrawler database objects. */
@UtilityMarker
public final class VertexUtility {

  public static DatabaseObjectVertexId createVertexId(final DatabaseObject databaseObject) {
    Objects.requireNonNull(databaseObject, "No database object provided");
    return new DatabaseObjectVertexId(
        databaseObject.key(), ConceptualObjectType.of(databaseObject).orElse(null));
  }

  private VertexUtility() {
    // Prevent instantiation
  }
}
