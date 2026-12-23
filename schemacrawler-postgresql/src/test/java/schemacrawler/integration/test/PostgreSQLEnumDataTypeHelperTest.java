/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.integration.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static schemacrawler.plugin.EnumDataTypeInfo.EnumDataTypeTypes.enumerated_column;
import static schemacrawler.plugin.EnumDataTypeInfo.EnumDataTypeTypes.not_enumerated;
import static us.fatehi.test.utility.TestObjectUtility.mockConnection;
import static us.fatehi.test.utility.TestObjectUtility.mockResultSet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.plugin.EnumDataTypeInfo;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.server.postgresql.PostgreSQLEnumDataTypeHelper;
import schemacrawler.test.utility.DisableLogging;
import us.fatehi.test.utility.TestObjectUtility.Results;

@DisableLogging
public class PostgreSQLEnumDataTypeHelperTest {

  private static Column column(final String schemaName) {
    final Table table = mock(Table.class);
    when(table.getSchema()).thenReturn(new SchemaReference(null, schemaName));
    when(table.getName()).thenReturn("table");

    final Column column = mock(Column.class);
    when(column.getParent()).thenReturn(table);
    when(column.getName()).thenReturn("column");
    return column;
  }

  private static Connection connectionWithResults(final Results results) throws Exception {
    final Connection connection = mockConnection();
    final PreparedStatement statement = mock(PreparedStatement.class);
    when(connection.prepareStatement(anyString())).thenReturn(statement);
    when(statement.executeQuery()).thenAnswer(invocation -> mockResultSet(results));
    return connection;
  }

  private static ColumnDataType enumColumnDataType(final String schemaName) {
    final ColumnDataType columnDataType = mock(ColumnDataType.class);
    when(columnDataType.getName()).thenReturn("mood");
    when(columnDataType.getSchema()).thenReturn(new SchemaReference(null, schemaName));
    when(columnDataType.isEnumerated()).thenReturn(true);
    when(columnDataType.getEnumValues()).thenReturn(List.of("low", "high"));
    return columnDataType;
  }

  @Test
  public void testGetEnumDataTypeInfo() throws Exception {
    final Column column = column("other");
    final ColumnDataType columnDataType = enumColumnDataType("other");
    final Connection connection =
        connectionWithResults(new Results(new String[] {"ENUM_LABEL"}, null));

    final PostgreSQLEnumDataTypeHelper helper = new PostgreSQLEnumDataTypeHelper();
    final EnumDataTypeInfo enumDataTypeInfo =
        helper.getEnumDataTypeInfo(column, columnDataType, connection);

    assertThat(enumDataTypeInfo.getType(), is(not_enumerated));

    final List<String> enumValues = enumDataTypeInfo.getEnumValues();

    assertThat(enumValues.size(), is(0));
  }

  @Test
  public void testColumnDataTypeWithoutSchema() throws Exception {
    final Column column = column("other");
    final ColumnDataType columnDataType = mock(ColumnDataType.class);
    final Connection connection =
        connectionWithResults(new Results(new String[] {"ENUM_LABEL"}, null));

    final PostgreSQLEnumDataTypeHelper helper = new PostgreSQLEnumDataTypeHelper();
    final EnumDataTypeInfo enumDataTypeInfo =
        helper.getEnumDataTypeInfo(column, columnDataType, connection);

    assertThat(enumDataTypeInfo.getType(), is(not_enumerated));
    assertThat(enumDataTypeInfo.getEnumValues(), is(List.of()));
  }

  @Test
  public void testGetEnumValues() throws Exception {
    final Column column = column("other");
    final ColumnDataType columnDataType = enumColumnDataType("other");
    final Connection connection =
        connectionWithResults(
            new Results(
                new String[] {"TYPE_CATALOG", "TYPE_SCHEMA", "TYPE_NAME", "ENUM_LABEL"},
                new Object[][] {
                  {null, "other", columnDataType.getName(), "low"},
                  {null, "other", columnDataType.getName(), "high"}
                }));

    final PostgreSQLEnumDataTypeHelper helper = new PostgreSQLEnumDataTypeHelper();

    EnumDataTypeInfo enumDataTypeInfo;
    List<String> enumValues;
    // Test column data type first time
    enumDataTypeInfo = helper.getEnumDataTypeInfo(column, columnDataType, connection);

    assertThat(enumDataTypeInfo.getType(), is(enumerated_column));

    enumValues = enumDataTypeInfo.getEnumValues();

    assertThat(enumValues, is(List.of("low", "high")));

    // Test column data type second time
    enumDataTypeInfo = helper.getEnumDataTypeInfo(column, columnDataType, connection);

    assertThat(enumDataTypeInfo.getType(), is(enumerated_column));

    assertThat(enumDataTypeInfo.getEnumValues(), is(List.of("low", "high")));
  }

  @Test
  public void testSQLException() throws Exception {
    final Column column = column("other");
    final ColumnDataType columnDataType = enumColumnDataType("other");
    final Connection connection = mockConnection();
    when(connection.prepareStatement(anyString())).thenThrow(SQLException.class);

    final PostgreSQLEnumDataTypeHelper helper = new PostgreSQLEnumDataTypeHelper();
    final EnumDataTypeInfo enumDataTypeInfo =
        helper.getEnumDataTypeInfo(column, columnDataType, connection);

    assertThat(enumDataTypeInfo.getType(), is(not_enumerated));

    final List<String> enumValues = enumDataTypeInfo.getEnumValues();

    assertThat(enumValues.size(), is(0));
  }
}
