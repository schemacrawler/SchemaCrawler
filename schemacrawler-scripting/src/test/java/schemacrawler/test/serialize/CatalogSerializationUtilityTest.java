/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.serialize;

import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaRetrievalOptionsDefault;
import static schemacrawler.test.utility.DatabaseTestUtility.validateSchema;
import static schemacrawler.tools.utility.SchemaCrawlerUtility.getCatalog;

import java.io.OutputStream;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.serialization.SnapshotFile;
import schemacrawler.test.utility.DatabaseTestUtility;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.tools.command.serialize.options.SerializationFormat;
import schemacrawler.tools.formatter.serialize.JavaSerializedCatalog;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.utility.IOUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class CatalogSerializationUtilityTest {

  @Test
  public void catalogSerialization(final DatabaseConnectionSource dataSource) throws Exception {
    final SchemaCrawlerOptions schemaCrawlerOptions =
        DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

    final Catalog catalog =
        getCatalog(
            dataSource,
            schemaRetrievalOptionsDefault,
            schemaCrawlerOptions,
            ConfigUtility.newConfig());
    validateSchema(catalog);

    final Path testOutputFile = IOUtility.createTempFilePath("sc_serialization", "ser.gz");
    try (final OutputStream out =
            Files.newOutputStream(testOutputFile, WRITE, CREATE, TRUNCATE_EXISTING);
        final GZIPOutputStream gzipOut = new GZIPOutputStream(out)) {
      final JavaSerializedCatalog javaSerializedCatalogForSave = new JavaSerializedCatalog(catalog);
      javaSerializedCatalogForSave.save(gzipOut);
    }

    // Load the compressed catalog as a snapshot
    final Catalog catalogDeserialized = new SnapshotFile(testOutputFile).load();
    assertThat(catalogDeserialized, is(notNullValue()));
    validateSchema(catalogDeserialized);
  }

  @Test
  public void textFormatsLeaveOutConnectionUrl(final DatabaseConnectionSource dataSource) {
    final Catalog catalog =
        getCatalog(
            dataSource,
            schemaRetrievalOptionsDefault,
            DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel,
            ConfigUtility.newConfig());
    assertThat(catalog.getJdbcDriverInfo().getConnectionUrl(), containsString("jdbc:hsqldb:"));

    for (final SerializationFormat format :
        List.of(
            SerializationFormat.json, SerializationFormat.yaml, SerializationFormat.compact_json)) {
      final StringWriter writer = new StringWriter();
      format.newSerializer(catalog).save(writer);
      final String output = writer.toString();

      assertThat(format.name(), output, containsString("HSQL Database Engine"));
      assertThat(format.name(), output, not(containsString("jdbc:hsqldb:")));
      assertThat(format.name(), output, not(containsString("connection-url")));
      assertThat(format.name(), output, not(containsString("driver-properties")));
    }
  }

  @Test
  public void deserializeNullPath() {
    assertThrows(NullPointerException.class, () -> new SnapshotFile(null));
  }
}
