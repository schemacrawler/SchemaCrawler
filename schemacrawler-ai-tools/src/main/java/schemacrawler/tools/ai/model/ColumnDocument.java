/*
 * SchemaCrawler AI
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: BUSL-1.1
 */

package schemacrawler.tools.ai.model;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.isBlank;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import schemacrawler.schema.Column;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import tools.jackson.databind.node.ObjectNode;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonPropertyOrder({
  "full_name",
  "name",
  "remarks",
  "data_type",
  "is_nullable",
  "foreign_key_to",
  "foreign_keys_to"
})
public final class ColumnDocument implements Document {

  @Serial private static final long serialVersionUID = 5110252842937512910L;

  private final String fullName;
  private final String columnName;
  private final String dataType;
  private final boolean isNullable;
  private final String defaultValue;
  private final String remarks;
  private final String referencedColumn;
  private final List<String> referencedColumns;

  /**
   * Creates a column document.
   *
   * @param column Column
   * @param pkColumns Columns referenced by the foreign keys that the column is part of, in foreign
   *     key name order
   */
  ColumnDocument(final Column column, final List<Column> pkColumns) {
    requireNonNull(column, "No column provided");
    requireNonNull(pkColumns, "No referenced columns provided");

    fullName = column.getFullName();
    columnName = column.getName();

    dataType = column.getColumnDataType().getName();

    isNullable = column.isNullable();
    if (column.hasDefaultValue()) {
      defaultValue = column.getDefaultValue();
    } else {
      defaultValue = null;
    }

    final String remarks = column.getRemarks();
    if (!isBlank(remarks)) {
      this.remarks = remarks;
    } else {
      this.remarks = null;
    }

    if (pkColumns.isEmpty()) {
      referencedColumn = null;
    } else {
      referencedColumn = pkColumns.get(0).getFullName();
    }
    // A column in more than one foreign key lists every column it references
    final List<String> referencedColumnNames = new ArrayList<>();
    if (pkColumns.size() > 1) {
      for (final Column pkColumn : pkColumns) {
        referencedColumnNames.add(pkColumn.getFullName());
      }
    }
    referencedColumns = referencedColumnNames;
  }

  public String getDataType() {
    return dataType;
  }

  public String getDefaultValue() {
    return defaultValue;
  }

  public String getFullName() {
    return fullName;
  }

  @Override
  public String getName() {
    return columnName;
  }

  @JsonProperty("foreign_key_to")
  public String getReferencedColumn() {
    return referencedColumn;
  }

  @JsonProperty("foreign_keys_to")
  public List<String> getReferencedColumns() {
    return referencedColumns;
  }

  public String getRemarks() {
    return remarks;
  }

  public boolean isNullable() {
    return isNullable;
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
