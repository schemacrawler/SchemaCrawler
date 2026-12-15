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
import static org.mockito.Mockito.when;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.schema;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.util.List;
import java.util.logging.Level;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseInfo;
import schemacrawler.schema.Schema;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.HeaderAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class SchemaAndHeaderBuilderTest {

  private Model model;
  private ShapeContext context;

  @Test
  @CaptureLogs
  public void blankSchemaHasNoLabelAndNoWarning(final CapturedLogs logs) {
    final Schema schema = schema(null, null);
    new SchemaBuilder(context, schema, List.of()).build();

    final Resource node = model.getResource(BASE + "_/");
    assertThat(node.hasProperty(RDF.type, DCAT.Dataset), is(true));
    assertThat(node.hasProperty(RDFS.label), is(false));
    assertThat(node.hasProperty(DCTerms.title), is(false));
    assertThat(
        node.hasProperty(model.createProperty(ObjectAnnotation.identifier.iri())), is(false));
    assertThat(logs.contains(Level.WARNING, ""), is(false));
  }

  @Test
  public void headerWithATitle() {
    final Catalog catalog = mock(Catalog.class);
    final DatabaseInfo info = mock(DatabaseInfo.class);
    when(info.getProductName()).thenReturn("HSQL Database Engine");
    when(info.getProductVersion()).thenReturn("2.7.4");
    when(catalog.getDatabaseInfo()).thenReturn(info);
    final Schema schema = schema(null, "PUBLIC");
    final Schema emptySchema = schema(null, "EMPTY");
    when(catalog.getSchemas()).thenReturn(List.of(schema, emptySchema));
    when(catalog.getTables(schema)).thenReturn(List.of(table("PUBLIC", "BOOKS")));
    new HeaderBuilder(context, catalog, "Shop database").build();

    final Resource node = model.getResource(BASE);
    assertThat(node.hasProperty(RDF.type, OWL2.Ontology), is(true));
    assertThat(node.hasProperty(RDF.type, DCAT.Catalog), is(true));
    assertThat(node.getProperty(RDFS.label).getString(), is("Shop database"));
    assertThat(node.getProperty(DCTerms.title).getString(), is("Shop database"));
    assertThat(node.hasProperty(DCAT.dataset, model.getResource(BASE + "PUBLIC/")), is(true));
    assertThat(node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/")), is(true));
    // A schema that has no table in the catalog is left out
    assertThat(node.listProperties(DCAT.dataset).toList().size(), is(1));
    assertThat(
        node.getProperty(model.createProperty(HeaderAnnotation.productName.iri())).getString(),
        is("HSQL Database Engine"));
    assertThat(
        node.getProperty(model.createProperty(HeaderAnnotation.productVersion.iri())).getString(),
        is("2.7.4"));
  }

  @Test
  public void headerWithoutATitleAndNoTimestamp() {
    final Catalog catalog = mock(Catalog.class);
    new HeaderBuilder(context, catalog, "  ").build();

    final Resource node = model.getResource(BASE);
    assertThat(node.hasProperty(RDFS.label), is(false));
    assertThat(node.hasProperty(DCTerms.title), is(false));
    assertThat(node.hasProperty(DCTerms.created), is(false));
    assertThat(node.hasProperty(DCTerms.modified), is(false));
    assertThat(node.isAnon(), is(false));
  }

  @Test
  public void namedSchemaIsADatasetWithItsTablesAsParts() {
    final Schema schema = schema(null, "PUBLIC");
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightTable authors = table("PUBLIC", "AUTHORS");
    new SchemaBuilder(context, schema, List.of(books, authors)).build();

    final Resource node = model.getResource(BASE + "PUBLIC/");
    assertThat(node.hasProperty(RDF.type, DCAT.Dataset), is(true));
    assertThat(node.getProperty(RDFS.label).getString(), is("PUBLIC"));
    assertThat(node.getProperty(DCTerms.title).getString(), is("PUBLIC"));
    assertThat(
        node.getProperty(model.createProperty(ObjectAnnotation.identifier.iri()))
            .getResource()
            .getURI(),
        is("catalog://schemas/PUBLIC"));
    assertThat(
        node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/BOOKS")), is(true));
    assertThat(
        node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/AUTHORS")), is(true));
  }

  @Test
  public void schemaIsMatchedToItsIdentifierByExactMatch() {
    new SchemaBuilder(context, schema(null, "PUBLIC"), List.of(table("PUBLIC", "BOOKS"))).build();

    assertThat(
        model
            .getResource(BASE + "PUBLIC/")
            .hasProperty(SKOS.exactMatch, model.getResource("catalog://schemas/PUBLIC")),
        is(true));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    final IdentifierAdapter identifiers = new IdentifierAdapter();
    context = new ShapeContext(model, iris, identifiers);
  }
}
