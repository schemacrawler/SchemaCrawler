/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.server.mysql;

import static java.util.Objects.requireNonNull;
import static java.util.regex.Pattern.CASE_INSENSITIVE;
import static us.fatehi.utility.Utility.isBlank;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import schemacrawler.plugin.EnumDataTypeHelper;
import schemacrawler.plugin.EnumDataTypeInfo;
import schemacrawler.plugin.EnumDataTypeInfo.EnumDataTypeTypes;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnDataType;

public class MySQLEnumDataTypeHelper implements EnumDataTypeHelper {

  private static final Pattern ENUM_PATTERN =
      Pattern.compile("^enum\\s*\\((.*)\\)$", CASE_INSENSITIVE | Pattern.DOTALL);

  private static char unescape(final char escaped) {
    return switch (escaped) {
      case '0' -> '\0';
      case 'b' -> '\b';
      case 'n' -> '\n';
      case 'r' -> '\r';
      case 't' -> '\t';
      case 'Z' -> 0x1A;
      default -> escaped;
    };
  }

  private static List<String> getEnumValues(final Column column) {
    requireNonNull(column, "No column provided");

    final String columnTypeString = column.getAttribute("COLUMN_TYPE");
    if (isBlank(columnTypeString)) {
      return List.of();
    }
    final Matcher matcher = ENUM_PATTERN.matcher(columnTypeString.trim());
    if (!matcher.matches()) {
      return List.of();
    }
    final String valueList = matcher.group(1);
    if (isBlank(valueList)) {
      return List.of();
    }

    final List<String> enumValues = new ArrayList<>();
    int position = 0;
    while (position < valueList.length()) {
      while (position < valueList.length() && Character.isWhitespace(valueList.charAt(position))) {
        position++;
      }
      if (position == valueList.length() || valueList.charAt(position) != '\'') {
        return List.of();
      }
      position++;

      final StringBuilder enumValue = new StringBuilder();
      boolean closed = false;
      while (position < valueList.length()) {
        final char current = valueList.charAt(position++);
        if (current == '\\') {
          if (position == valueList.length()) {
            return List.of();
          }
          enumValue.append(unescape(valueList.charAt(position++)));
        } else if (current == '\'') {
          if (position < valueList.length() && valueList.charAt(position) == '\'') {
            enumValue.append('\'');
            position++;
          } else {
            closed = true;
            break;
          }
        } else {
          enumValue.append(current);
        }
      }
      if (!closed) {
        return List.of();
      }
      enumValues.add(enumValue.toString());

      while (position < valueList.length() && Character.isWhitespace(valueList.charAt(position))) {
        position++;
      }
      if (position < valueList.length()) {
        if (valueList.charAt(position++) != ',' || position == valueList.length()) {
          return List.of();
        }
      }
    }
    return enumValues;
  }

  @Override
  public EnumDataTypeInfo getEnumDataTypeInfo(
      final Column column, final ColumnDataType columnDataType, final Connection connection) {
    requireNonNull(column, "No column provided");
    final List<String> enumValues = getEnumValues(column);
    final EnumDataTypeTypes enumType;
    if (enumValues.isEmpty()) {
      enumType = EnumDataTypeTypes.not_enumerated;
    } else {
      enumType = EnumDataTypeTypes.enumerated_column;
    }
    return new EnumDataTypeInfo(enumType, enumValues);
  }
}
