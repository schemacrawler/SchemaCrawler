/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.nio.file.Files.newInputStream;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.READ;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.DatabaseTestUtility.validateSchema;
import static us.fatehi.test.utility.TestUtility.fileHeaderOf;
import static us.fatehi.utility.IOUtility.isFileReadable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.importance.model.VertexUtility;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.importance.utility.ImportanceModelSerializer;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Table;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.serialization.SnapshotFile;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.vocabulary.TestVocabularies;
import schemacrawler.vocabulary.VocabularyTerm;
import us.fatehi.utility.IOUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
class ImportanceModelJavaSerializationTest {

  /** Serial version of the model class before it contained the vocabulary. */
  private static final long OLD_SERIAL_VERSION_UID = -2772896374981270459L;

  private static int indexOf(final byte[] bytes, final byte[] target) {
    for (int i = 0; i <= bytes.length - target.length; i++) {
      if (Arrays.equals(bytes, i, i + target.length, target, 0, target.length)) {
        return i;
      }
    }
    throw new IllegalStateException("Class name not found in the serialized model");
  }

  private Catalog catalog;

  private ImportanceModel importanceModel;

  @Test
  void importanceModelSerializationWithJava(final DatabaseConnectionSource connectionSource)
      throws Exception {
    final Path testOutputFile = IOUtility.createTempFilePath("sc_importance_model", "ser");
    try (final OutputStream out =
        Files.newOutputStream(testOutputFile, WRITE, CREATE, TRUNCATE_EXISTING)) {
      new ImportanceModelSerializer().write(importanceModel, out);
    }
    assertThat("Importance model was not serialized", isFileReadable(testOutputFile), is(true));
    assertThat(fileHeaderOf(testOutputFile), is("ACED"));

    final ImportanceModel deserializedImportanceModel;
    try (final InputStream in = newInputStream(testOutputFile, READ)) {
      deserializedImportanceModel = new ImportanceModelSerializer().read(in);
    }

    assertThat(deserializedImportanceModel, is(notNullValue()));
    assertThat(
        deserializedImportanceModel.getCatalogGraph().vertexSet(),
        hasSize(importanceModel.getCatalogGraph().vertexSet().size()));
    assertThat(
        deserializedImportanceModel.getCatalogGraph().edgeSet(),
        hasSize(importanceModel.getCatalogGraph().edgeSet().size()));
    assertThat(
        deserializedImportanceModel.getTableVertexIds(),
        hasSize(importanceModel.getTableVertexIds().size()));
    assertThat(deserializedImportanceModel.getTableClusters(), hasSize(greaterThan(0)));

    final Table table = catalog.getTables().stream().findFirst().orElseThrow();
    final DatabaseObjectVertexId tableVertexId = VertexUtility.createVertexId(table);
    assertThat(
        deserializedImportanceModel.lookupTableByVertexId(tableVertexId).isPresent(), is(true));
    assertThat(
        deserializedImportanceModel.lookupTableImportance(tableVertexId).isPresent(), is(true));
  }

  @BeforeEach
  void loadImportanceModel(final Connection connection) {
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
    try {
      catalog = getCatalog(connection, schemaCrawlerOptions);
    } catch (final Exception e) {
      fail("Catalog not loaded", e);
    }
    validateSchema(catalog);
    importanceModel = ImportanceModelBuilder.builder(catalog).build();
  }

  @Test
  void importanceIsKeptInTheModelAndNotInTheCatalog() throws Exception {
    for (final Table table : catalog.getTables()) {
      assertThat(table.getAttribute(TableImportance.class.getName()), is(nullValue()));
    }

    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    new ImportanceModelSerializer().write(importanceModel, bytes);
    final ImportanceModel copy =
        new ImportanceModelSerializer().read(new ByteArrayInputStream(bytes.toByteArray()));
    for (final DatabaseObjectVertexId vertexId : importanceModel.getTableVertexIds()) {
      assertThat(
          copy.lookupTableImportance(vertexId),
          is(importanceModel.lookupTableImportance(vertexId)));
    }

    final SnapshotFile snapshot =
        new SnapshotFile(IOUtility.createTempFilePath("sc_importance_catalog", "ser"));
    snapshot.save(catalog);
    assertThat(snapshot.load().getTables(), hasSize(catalog.getTables().size()));
  }

  @Test
  void rejectsAnImportanceModelWrittenBeforeTheVocabularyWasAdded() throws Exception {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    new ImportanceModelSerializer().write(importanceModel, bytes);
    final byte[] snapshot = bytes.toByteArray();

    // Replace the serial version of the model class with the one from before the
    // vocabulary
    final byte[] className =
        "schemacrawler.importance.model.implementation.ImmutableImportanceModel"
            .getBytes(StandardCharsets.UTF_8);
    final int uidPosition = indexOf(snapshot, className) + className.length;
    ByteBuffer.wrap(snapshot).putLong(uidPosition, OLD_SERIAL_VERSION_UID);

    assertThrows(
        ExecutionRuntimeException.class,
        () -> new ImportanceModelSerializer().read(new ByteArrayInputStream(snapshot)));
  }

  @Test
  void rejectsNullSerializationInputs() {
    assertThrows(NullPointerException.class, () -> new ImportanceModelSerializer().read(null));
    assertThrows(
        NullPointerException.class,
        () -> new ImportanceModelSerializer().write(null, OutputStream.nullOutputStream()));
    assertThrows(
        NullPointerException.class,
        () -> new ImportanceModelSerializer().write(importanceModel, null));
  }

  @Test
  void vocabularyTermsSurviveSerialization() throws Exception {
    final List<VocabularyTerm> terms =
        List.of(
            new VocabularyTerm("orders", "order", 7),
            new VocabularyTerm("customer", "customer", 5));
    final Map<NamedObjectKey, List<VocabularyTerm>> termsByOwner = new HashMap<>();
    for (final Table table : catalog.getTables()) {
      termsByOwner.put(table.key(), terms);
    }
    final ImportanceModel model =
        ImportanceModelBuilder.builder(catalog)
            .withVocabulary(TestVocabularies.of(terms, termsByOwner, true))
            .build();
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    new ImportanceModelSerializer().write(model, bytes);

    final ImportanceModel copy =
        new ImportanceModelSerializer().read(new ByteArrayInputStream(bytes.toByteArray()));

    assertThat(copy.getVocabulary().isTrusted(), is(true));
    assertThat(copy.getVocabulary().terms(), is(terms));
    for (final Table table : catalog.getTables()) {
      assertThat(copy.getVocabulary().termsOf(table.key()), is(terms));
    }
  }
}
