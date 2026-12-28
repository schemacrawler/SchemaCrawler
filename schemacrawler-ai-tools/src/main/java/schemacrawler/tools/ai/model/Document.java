/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;
import tools.jackson.databind.node.ObjectNode;

public interface Document extends Serializable {

  @JsonProperty("name")
  String getName();

  ObjectNode toObjectNode();
}
