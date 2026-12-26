/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.foreignKey;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.sql.JDBCType;
import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.ForeignKey;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;

@EnabledOnJava21
public class ShaclShapeIrisTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";

  private final ShaclShapeIris shapeIris = new ShaclShapeIris(BASE);

  @Test
  public void columnShape() {
    final LightTable books = table("PUBLIC", "BOOKS");
    assertThat(
        shapeIris.columnShape(column(books, "TITLE", JDBCType.VARCHAR, false)).str(),
        is(BOOKS + "#shape:TITLE"));
    assertThat(
        shapeIris.columnShape(column(books, "ref-AUTHOR_ID", JDBCType.VARCHAR, false)).str(),
        is(BOOKS + "#shape:ref-AUTHOR_ID"));
  }

  @Test
  public void encodedNames() {
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightColumn column = column(books, "a:b;c", JDBCType.VARCHAR, false);
    assertThat(shapeIris.columnShape(column).str(), is(BOOKS + "#shape:a%3Ab%3Bc"));
    assertThat(
        shapeIris.uniquenessShape(books, List.of(column)).str(), is(BOOKS + "#unique:a%3Ab%3Bc"));
  }

  @Test
  public void keyShapes() {
    final LightTable lines = table("PUBLIC", "ORDER_LINES");
    final LightTable orders = table("PUBLIC", "ORDERS");
    final LightColumn orderId = column(lines, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(lines, "LINE_NO", JDBCType.INTEGER, false);
    final LightColumn id = column(orders, "ID", JDBCType.INTEGER, false);
    final LightColumn line = column(orders, "LINE", JDBCType.INTEGER, false);
    final ForeignKey foreignKey =
        foreignKey(
            lines, "FK_LINES_ORDERS", orders, new Column[][] {{orderId, id}, {lineNo, line}});

    assertThat(
        shapeIris.foreignKeyShape(foreignKey).str(),
        is(BASE + "PUBLIC/ORDER_LINES#shape:ref-ORDER_ID;LINE_NO"));
    assertThat(
        shapeIris.uniquenessShape(lines, List.of(orderId, lineNo)).str(),
        is(BASE + "PUBLIC/ORDER_LINES#unique:ORDER_ID;LINE_NO"));
  }
}
