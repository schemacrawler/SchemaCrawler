/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static schemacrawler.shacl.generate.MockMetadata.BASE;
import static schemacrawler.shacl.generate.MockMetadata.column;
import static schemacrawler.shacl.generate.MockMetadata.model;
import static schemacrawler.shacl.generate.MockMetadata.table;

import java.sql.JDBCType;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

@EnabledOnJava21
public class TableBuilderTest {

  private Model model;
  private TableBuilder builder;

  @Test
  public void noTargetClassIsWritten() {
    final Table table = table("PUBLIC", "BOOKS");
    column(table, "ID", JDBCType.INTEGER, false);
    builder.build(table);

    assertThat(model.listStatements(null, SHACLM.targetClass, (RDFNode) null).hasNext(), is(false));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    final IdentifierAdapter identifiers = new IdentifierAdapter();
    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    builder =
        new TableBuilder(
            model,
            iris,
            identifiers,
            new ColumnBuilder(model, iris, identifiers),
            new ForeignKeyBuilder(model, iris, identifiers, keyColumns),
            new UniquenessBuilder(model, iris, identifiers, keyColumns),
            new ConstraintBuilder(model, iris, identifiers));
  }

  @Test
  public void simpleTypeNameAndSchema() {
    final Table view = table("PUBLIC", "BOOK_TITLES");
    when(view.getTableType()).thenReturn(new TableType("view"));
    builder.build(table("PUBLIC", "BOOKS"));
    builder.build(view);

    final Property typeName = model.createProperty(ShaclAnnotations.SIMPLE_TYPE_NAME);
    final Property schema = model.createProperty(ShaclAnnotations.SCHEMA);
    final Resource books = model.getResource(BASE + "PUBLIC/BOOKS");
    assertThat(books.getProperty(typeName).getString(), is("table"));
    assertThat(books.getProperty(schema).getString(), is("PUBLIC"));
    // A table is not a dependent object
    assertThat(books.hasProperty(model.createProperty(ShaclAnnotations.PARENT)), is(false));
    assertThat(
        books.hasProperty(model.createProperty(ShaclAnnotations.PARENT_IDENTIFIER)), is(false));
    assertThat(
        books.getProperty(model.createProperty(ShaclAnnotations.NAME)).getString(), is("BOOKS"));
    assertThat(
        model.getResource(BASE + "PUBLIC/BOOK_TITLES").getProperty(typeName).getString(),
        is("view"));
  }

  @Test
  public void tableWithoutRemarksAndAView() {
    final Table remarkless = table("PUBLIC", "AUTHORS");
    when(remarkless.getRemarks()).thenReturn("  ");
    final Table view = table("PUBLIC", "BOOK_TITLES");
    when(view.getTableType()).thenReturn(new TableType("view"));
    builder.build(remarkless);
    builder.build(view);

    assertThat(
        model.getResource(BASE + "PUBLIC/AUTHORS").hasProperty(SHACLM.description), is(false));
    assertThat(
        model
            .getResource(BASE + "PUBLIC/BOOK_TITLES")
            .getProperty(model.createProperty(ShaclAnnotations.TABLE_TYPE))
            .getString(),
        is("view"));
    assertThat(
        model
            .getResource(BASE + "PUBLIC/AUTHORS")
            .getProperty(model.createProperty(ShaclAnnotations.TABLE_TYPE))
            .getString(),
        is("table"));
  }

  @Test
  public void tableWithRemarks() {
    final Table table = table("PUBLIC", "BOOKS");
    when(table.getRemarks()).thenReturn("Books in the catalog");
    column(table, "ID", JDBCType.INTEGER, false);
    builder.build(table);

    final Resource node = model.getResource(BASE + "PUBLIC/BOOKS");
    assertThat(node.hasProperty(RDF.type, RDFS.Class), is(true));
    assertThat(node.hasProperty(RDF.type, SHACLM.NodeShape), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("BOOKS"));
    assertThat(node.getProperty(SHACLM.description).getString(), is("Books in the catalog"));
    assertThat(
        node.getProperty(model.createProperty(ShaclAnnotations.TABLE_TYPE)).getString(),
        is("table"));
    assertThat(
        node.getProperty(model.createProperty(ShaclAnnotations.IDENTIFIER)).getResource().getURI(),
        is("catalog://tables/PUBLIC.BOOKS"));
    assertThat(
        node.getProperty(model.createProperty(ShaclAnnotations.FULL_NAME)).getString(),
        is("PUBLIC.BOOKS"));
    assertThat(node.getProperty(DCTerms.isPartOf).getResource().getURI(), is(BASE + "PUBLIC/"));
    assertThat(node.listProperties(SHACLM.property).toList().size(), is(1));
  }
}
