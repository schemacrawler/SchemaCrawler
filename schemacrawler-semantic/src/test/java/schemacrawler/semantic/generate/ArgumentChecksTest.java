/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.command.RdfOutputFormat;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.semantic.datatype.ColumnTypes;
import schemacrawler.semantic.render.RdfWriter;

@EnabledOnJava21
public class ArgumentChecksTest {

  private Model model;
  private DirectMappingIris iris;
  private IdentifierAdapter identifiers;
  private Table table;
  private Resource tableNode;

  @Test
  public void builderMethodsRejectMissingArguments() {
    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    final ColumnBuilder columns = new ColumnBuilder(model, iris, identifiers);
    final ConstraintBuilder constraints = new ConstraintBuilder(model, iris, identifiers);
    final ForeignKeyBuilder foreignKeys =
        new ForeignKeyBuilder(model, iris, identifiers, keyColumns);
    final UniquenessBuilder uniqueness =
        new UniquenessBuilder(model, iris, identifiers, keyColumns);

    assertThrows(NullPointerException.class, () -> columns.build(null, tableNode));
    assertThrows(NullPointerException.class, () -> columns.build(table, null));
    assertThrows(NullPointerException.class, () -> constraints.build(table, null));
    assertThrows(NullPointerException.class, () -> foreignKeys.build(null, tableNode));
    assertThrows(NullPointerException.class, () -> uniqueness.build(table, null));
    assertThrows(NullPointerException.class, () -> uniqueness.isKey(table, null));
    assertThrows(NullPointerException.class, () -> keyColumns.keyColumns(null, null, null));
    assertThrows(NullPointerException.class, () -> keyColumns.foreignKeyColumns(tableNode, null));
    assertThrows(
        NullPointerException.class,
        () -> new InverseLinkBuilder(model, iris, identifiers, uniqueness).build(null));
    assertThrows(
        NullPointerException.class,
        () -> new HeaderBuilder(model, iris, identifiers).build(null, List.of(), ""));
    assertThrows(
        NullPointerException.class,
        () -> new SchemaBuilder(model, iris, identifiers).build(table.getSchema(), null));
  }

  @Test
  public void columnTypesAndWriterRejectMissingArguments() {
    assertThrows(NullPointerException.class, () -> ColumnTypes.javaSqlType(null));
    assertThrows(NullPointerException.class, () -> ColumnTypes.vendorTypeName(null));
    final RdfWriter writer = new RdfWriter(SemanticOptionsBuilder.builder().toOptions(), null);
    assertThrows(NullPointerException.class, () -> writer.write(null, RdfOutputFormat.turtle));
  }

  @Test
  public void constructorsRejectMissingCollaborators() {
    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    assertThrows(
        NullPointerException.class, () -> new ForeignKeyBuilder(model, iris, identifiers, null));
    assertThrows(
        NullPointerException.class, () -> new UniquenessBuilder(model, iris, identifiers, null));
    assertThrows(
        NullPointerException.class, () -> new InverseLinkBuilder(model, iris, identifiers, null));
    assertThrows(
        NullPointerException.class,
        () ->
            new TableBuilder(
                model,
                iris,
                identifiers,
                null,
                null,
                null,
                new ConstraintBuilder(model, iris, identifiers)));
    assertThrows(NullPointerException.class, () -> new ColumnBuilder(null, iris, identifiers));
    assertThrows(NullPointerException.class, () -> new SchemaBuilder(model, null, identifiers));
    assertThrows(NullPointerException.class, () -> new HeaderBuilder(model, iris, null));
    assertThrows(
        NullPointerException.class,
        () -> new ForeignKeyBuilder(model, iris, identifiers, keyColumns).build(table, null));
  }

  @Test
  public void identifiersAndIrisRejectMissingArguments() {
    assertThrows(NullPointerException.class, () -> identifiers.of((Catalog) null));
    assertThrows(NullPointerException.class, () -> identifiers.of((DatabaseObject) null));
    assertThrows(NullPointerException.class, () -> identifiers.of((Schema) null));
    assertThrows(NullPointerException.class, () -> identifiers.ofKeyColumn(null, 1));
    assertThrows(NullPointerException.class, () -> iris.schema((Schema) null));
    assertThrows(NullPointerException.class, () -> iris.table((Table) null));
    assertThrows(NullPointerException.class, () -> iris.column((Column) null));
    assertThrows(NullPointerException.class, () -> iris.foreignKey((ForeignKey) null));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    iris = new DirectMappingIris(BASE);
    identifiers = new IdentifierAdapter();
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BASE + "PUBLIC/BOOKS");
  }
}
