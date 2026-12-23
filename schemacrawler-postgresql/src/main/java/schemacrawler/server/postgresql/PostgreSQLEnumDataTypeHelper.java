/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.server.postgresql;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.database.DatabaseUtility.checkConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.plugin.EnumDataTypeHelper;
import schemacrawler.plugin.EnumDataTypeInfo;
import schemacrawler.plugin.EnumDataTypeInfo.EnumDataTypeTypes;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schemacrawler.Query;
import schemacrawler.schemacrawler.QueryUtility;
import us.fatehi.utility.string.StringFormat;

public class PostgreSQLEnumDataTypeHelper implements EnumDataTypeHelper {
  private static final Logger LOGGER =
      Logger.getLogger(PostgreSQLEnumDataTypeHelper.class.getName());

  private static List<String> getEnumValues(
      final Column column, final ColumnDataType columnDataType, final Connection connection) {
    requireNonNull(column, "No column provided");
    requireNonNull(columnDataType, "No column data type provided");
    final Query query =
        QueryUtility.getQueryFromResource(
            "Get enum values for column data type", "/postgresql.information_schema/PG_ENUM.sql");
    final List<String> enumValues = new ArrayList<>();
    try (final PreparedStatement statement = connection.prepareStatement(query.query()); ) {
      statement.setString(1, column.getParent().getSchema().getName());
      statement.setString(2, column.getParent().getName());
      statement.setString(3, column.getName());
      statement.setString(4, columnDataType.getName());
      final ResultSet resultSet = statement.executeQuery();
      while (resultSet.next()) {
        enumValues.add(resultSet.getString(4));
      }
      return enumValues;
    } catch (final SQLException e) {
      LOGGER.log(Level.WARNING, e, new StringFormat("Error executing <%s>", query));
    }
    return List.of();
  }

  @Override
  public EnumDataTypeInfo getEnumDataTypeInfo(
      final Column column, final ColumnDataType columnDataType, final Connection connection) {

    requireNonNull(columnDataType, "No column data type provided");

    try {
      checkConnection(connection);
    } catch (final SQLException e) {
      LOGGER.log(Level.WARNING, "Could not obtain enumerated column values", e);
    }
    final List<String> enumValues = getEnumValues(column, columnDataType, connection);

    final EnumDataTypeTypes enumType;
    if (enumValues.isEmpty()) {
      enumType = EnumDataTypeTypes.not_enumerated;
    } else {
      enumType = EnumDataTypeTypes.enumerated_column;
    }
    return new EnumDataTypeInfo(enumType, enumValues);
  }
}
