/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.table;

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
import schemacrawler.test.utility.crawl.LightTable;

@EnabledOnJava21
public class ArgumentChecksTest {

  private Model model;
  private DirectMappingIris iris;
  private IdentifierIris identifiers;
  private LightTable table;
  private Resource tableNode;

  @Test
  public void builderMethodsRejectMissingArguments() {
    final ShapeContext context =
        new ShapeContext(mock(Catalog.class), model, iris, new ShaclShapeIris(BASE), identifiers);
    final KeyColumnContributor keyColumns = new KeyColumnContributor(context);
    final ColumnContributor columns = new ColumnContributor(context);
    final ConstraintContributor constraints = new ConstraintContributor(context);
    final ForeignKeyContributor foreignKeys = new ForeignKeyContributor(context, keyColumns);
    final UniquenessContributor uniqueness = new UniquenessContributor(context, keyColumns);

    assertThrows(NullPointerException.class, () -> columns.contribute(null, tableNode));
    assertThrows(NullPointerException.class, () -> columns.contribute(table, null));
    assertThrows(NullPointerException.class, () -> constraints.contribute(table, null));
    assertThrows(NullPointerException.class, () -> foreignKeys.contribute(null, tableNode));
    assertThrows(NullPointerException.class, () -> uniqueness.contribute(table, null));
    assertThrows(NullPointerException.class, () -> keyColumns.keyColumns(null, null, null));
    assertThrows(NullPointerException.class, () -> keyColumns.foreignKeyColumns(tableNode, null));
  }

  @Test
  public void columnTypesAndWriterRejectMissingArguments() {
    assertThrows(NullPointerException.class, () -> ColumnTypes.javaSqlType(null));
    assertThrows(NullPointerException.class, () -> ColumnTypes.vendorTypeName(null));
    final RdfWriter writer = new RdfWriter(SemanticOptionsBuilder.builder().toOptions());
    assertThrows(NullPointerException.class, () -> writer.write(null, RdfOutputFormat.turtle));
  }

  @Test
  public void constructorsRejectMissingCollaborators() {
    final ShapeContext context =
        new ShapeContext(mock(Catalog.class), model, iris, new ShaclShapeIris(BASE), identifiers);
    assertThrows(
        NullPointerException.class,
        () ->
            new ShapeContext(
                mock(Catalog.class), null, iris, new ShaclShapeIris(BASE), identifiers));
    assertThrows(
        NullPointerException.class,
        () ->
            new ShapeContext(
                mock(Catalog.class), model, null, new ShaclShapeIris(BASE), identifiers));
    assertThrows(
        NullPointerException.class,
        () -> new ShapeContext(mock(Catalog.class), model, iris, new ShaclShapeIris(BASE), null));
    assertThrows(
        NullPointerException.class,
        () -> new ShapeContext(null, model, iris, new ShaclShapeIris(BASE), identifiers));
    assertThrows(NullPointerException.class, () -> new ColumnContributor(null));
    assertThrows(NullPointerException.class, () -> new ForeignKeyContributor(context, null));
    assertThrows(NullPointerException.class, () -> new UniquenessContributor(context, null));
    assertThrows(NullPointerException.class, () -> new TableContributor(context, null));
    assertThrows(NullPointerException.class, () -> new SchemaContributor(context, null));
    assertThrows(NullPointerException.class, () -> new CatalogContributor(null));
  }

  @Test
  public void identifiersAndIrisRejectMissingArguments() {
    assertThrows(
        NullPointerException.class, () -> identifiers.ofDatabaseObject((DatabaseObject) null));
    assertThrows(NullPointerException.class, () -> identifiers.ofSchema((Schema) null));
    assertThrows(NullPointerException.class, () -> identifiers.ofKeyColumn(null, "ID"));
    assertThrows(NullPointerException.class, () -> iris.schema((Schema) null));
    assertThrows(NullPointerException.class, () -> iris.table((Table) null));
    assertThrows(NullPointerException.class, () -> iris.column((Column) null));
    assertThrows(NullPointerException.class, () -> iris.foreignKey((ForeignKey) null));
    final ShaclShapeIris shapeIris = new ShaclShapeIris(BASE);
    assertThrows(NullPointerException.class, () -> shapeIris.columnShape(null));
    assertThrows(NullPointerException.class, () -> shapeIris.foreignKeyShape(null));
    assertThrows(NullPointerException.class, () -> shapeIris.uniquenessShape(null, null));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    iris = new DirectMappingIris(BASE);
    identifiers = new IdentifierIris();
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BASE + "PUBLIC/BOOKS");
  }
}
