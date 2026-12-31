/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.serialize;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.StringWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
import schemacrawler.tools.formatter.serialize.CatalogSerializer;
import schemacrawler.tools.formatter.serialize.CompactSerializedCatalog;
import schemacrawler.tools.formatter.serialize.JsonSerializedCatalog;
import schemacrawler.tools.formatter.serialize.YamlSerializedCatalog;

public class SerializedPrivilegesTest {

  @Test
  @DisplayName("Privileges are not written as JSON, YAML or compact JSON")
  public void noPrivileges() throws Exception {
    final Catalog catalog;
    try (final Connection connection =
            DriverManager.getConnection("jdbc:hsqldb:mem:serialized-privileges", "SA", "");
        final Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE PRIVILEGED (ID INT, NAME VARCHAR(20))");
      statement.execute("CREATE VIEW PRIVILEGED_VIEW AS SELECT ID FROM PRIVILEGED");
      statement.execute("GRANT SELECT ON PRIVILEGED TO PUBLIC");
      statement.execute("GRANT SELECT ON PRIVILEGED_VIEW TO PUBLIC");
      statement.execute("GRANT UPDATE (NAME) ON PRIVILEGED TO PUBLIC");
      catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    }
    for (final Table table : catalog.getTables()) {
      assertThat(table.getPrivileges(), is(not(empty())));
    }

    for (final CatalogSerializer serializer :
        List.of(
            new JsonSerializedCatalog(catalog),
            new YamlSerializedCatalog(catalog),
            new CompactSerializedCatalog(catalog))) {
      final StringWriter writer = new StringWriter();
      serializer.save(writer);
      final String output = writer.toString();

      assertThat(output, containsString("PRIVILEGED_VIEW"));
      assertThat(output, not(containsString("privileges")));
      assertThat(output, not(containsString("grantor")));
      assertThat(output, not(containsString("grantee")));
    }
  }
}
