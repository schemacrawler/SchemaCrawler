/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.path;

import java.util.List;
import java.util.Objects;
import schemacrawler.importance.model.DatabaseObjectVertexId;

/** An ordered relationship path and the confidence of the edges it required. */
public record PathResult(List<DatabaseObjectVertexId> path, boolean usesImpliedAssociations) {

  public PathResult {
    path = List.copyOf(Objects.requireNonNull(path, "No path provided"));
  }
}
