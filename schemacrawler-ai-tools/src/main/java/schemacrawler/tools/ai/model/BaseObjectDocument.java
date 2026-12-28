/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.model;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.io.Serial;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Sequence;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.TypedObject;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import tools.jackson.databind.node.ObjectNode;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonPropertyOrder({"full_name", "schema", "name", "type"})
public class BaseObjectDocument implements Document {

  @Serial private static final long serialVersionUID = -6765691827862270251L;

  private final String fullName;
  private final String schema;
  private final String name;
  private final String type;

  public BaseObjectDocument(final NamedObject namedObject) {
    requireNonNull(namedObject, "No named object provided");

    fullName = namedObject.getFullName();

    if (namedObject instanceof final DatabaseObject databaseObject) {
      final String schemaName = databaseObject.getSchema().getFullName();
      if (isBlank(schemaName)) {
        schema = null;
      } else {
        schema = trimToEmpty(schemaName);
      }
    } else {
      schema = null;
    }

    name = namedObject.getName();

    if (namedObject instanceof final TypedObject<?> typedObject) {
      type = typedObject.getType().toString().toLowerCase();
    } else if (namedObject instanceof Synonym) {
      type = "synonym";
    } else if (namedObject instanceof Sequence) {
      type = "sequence";
    } else if (namedObject instanceof Schema) {
      type = "schema";
    } else {
      type = null;
    }
  }

  public String getFullName() {
    return fullName;
  }

  @Override
  public String getName() {
    return name;
  }

  public String getSchema() {
    return schema;
  }

  public String getType() {
    return type;
  }

  @Override
  public ObjectNode toObjectNode() {
    return mapper.valueToTree(this);
  }

  @Override
  public String toString() {
    return toObjectNode().toString();
  }
}
