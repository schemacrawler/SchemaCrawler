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
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.table;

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
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.TableType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.semantic.annotations.TableAnnotation;
import schemacrawler.test.utility.crawl.LightTable;

@EnabledOnJava21
public class TableContributorTest {

  private Model model;
  private ShapeContext context;

  @Test
  public void noTargetClassIsWritten() {
    final LightTable table = table("PUBLIC", "BOOKS");
    column(table, "ID", JDBCType.INTEGER, false);
    new TableContributor(context, table).contribute();

    assertThat(model.listStatements(null, SHACLM.targetClass, (RDFNode) null).hasNext(), is(false));
  }

  @Test
  public void objectTypeAndSchema() {
    final LightTable view = table("PUBLIC", "BOOK_TITLES");
    view.setTableType(new TableType("view"));
    new TableContributor(context, table("PUBLIC", "BOOKS")).contribute();
    new TableContributor(context, view).contribute();

    final Property typeName = model.createProperty(FacetIris.iri(ObjectAnnotation.objectType));
    final Property schema = model.createProperty(FacetIris.iri(ObjectAnnotation.schema));
    final Resource books = model.getResource(BASE + "PUBLIC/BOOKS");
    assertThat(
        books.getProperty(typeName).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.table)));
    assertThat(books.getProperty(schema).getString(), is("PUBLIC"));
    // A table is not a dependent object
    assertThat(
        books.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.parent))), is(false));
    assertThat(
        books.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.parentIdentifier))),
        is(false));
    assertThat(
        books.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.name))).getString(),
        is("BOOKS"));
    assertThat(
        model.getResource(BASE + "PUBLIC/BOOK_TITLES").getProperty(typeName).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.view)));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    context =
        new ShapeContext(
            mock(Catalog.class),
            model,
            new DirectMappingIris(BASE),
            new ShaclShapeIris(BASE),
            new IdentifierIris());
  }

  @Test
  public void tableWithoutRemarksAndAView() {
    final LightTable remarkless = table("PUBLIC", "AUTHORS");
    remarkless.setRemarks("  ");
    final LightTable view = table("PUBLIC", "BOOK_TITLES");
    view.setTableType(new TableType("view"));
    new TableContributor(context, remarkless).contribute();
    new TableContributor(context, view).contribute();

    assertThat(
        model.getResource(BASE + "PUBLIC/AUTHORS").hasProperty(SHACLM.description), is(false));
    assertThat(
        model
            .getResource(BASE + "PUBLIC/BOOK_TITLES")
            .getProperty(model.createProperty(FacetIris.iri(TableAnnotation.tableType)))
            .getString(),
        is("view"));
    assertThat(
        model
            .getResource(BASE + "PUBLIC/AUTHORS")
            .getProperty(model.createProperty(FacetIris.iri(TableAnnotation.tableType)))
            .getString(),
        is("table"));
  }

  @Test
  public void tableWithRemarks() {
    final LightTable table = table("PUBLIC", "BOOKS");
    table.setRemarks("Books in the catalog");
    column(table, "ID", JDBCType.INTEGER, false);
    new TableContributor(context, table).contribute();

    final Resource node = model.getResource(BASE + "PUBLIC/BOOKS");
    assertThat(node.hasProperty(RDF.type, RDFS.Class), is(true));
    assertThat(node.hasProperty(RDF.type, SHACLM.NodeShape), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("BOOKS"));
    assertThat(node.getProperty(SHACLM.description).getString(), is("Books in the catalog"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(TableAnnotation.tableType)))
            .getString(),
        is("table"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier)))
            .getResource()
            .getURI(),
        is("urn:dbcatalog:v0:*:table:*/PUBLIC/BOOKS"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.fullName)))
            .getString(),
        is("PUBLIC.BOOKS"));
    assertThat(node.getProperty(DCTerms.isPartOf).getResource().getURI(), is(BASE + "PUBLIC/"));
    assertThat(node.listProperties(SHACLM.property).toList().size(), is(1));
  }
}
