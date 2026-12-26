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
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.schema;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.List;
import java.util.logging.Level;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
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
import schemacrawler.schema.Schema;
import schemacrawler.schemacrawler.Version;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.CatalogAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class SchemaAndCatalogContributorTest {

  private Model model;
  private ShapeContext context;

  @Test
  @CaptureLogs
  public void blankSchemaHasAnIdentifierButNoLabelAndNoWarning(final CapturedLogs logs) {
    final Schema schema = schema(null, null);
    new SchemaContributor(context, schema).contribute();

    final Resource node = model.getResource(BASE + "_/");
    assertThat(node.hasProperty(RDFS.label), is(false));
    assertThat(node.hasProperty(DCTerms.title), is(false));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier)))
            .getResource()
            .getURI(),
        is("urn:dbcatalog:v0:*:schema:*/*"));
    assertThat(logs.contains(Level.WARNING, ""), is(false));
  }

  @Test
  public void catalogNodeListsOnlySchemasThatHaveTables() {
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightProcedure procedure = new LightProcedure(schema(null, "EMPTY"), "REPORT");
    final Catalog catalog = lightCatalog(List.of(books), List.of(procedure), List.of(), List.of());
    new CatalogContributor(contextFor(catalog)).contribute();

    final Resource node = model.getResource(BASE);
    assertThat(node.hasProperty(RDF.type, OWL2.Ontology), is(true));
    assertThat(node.hasProperty(RDF.type, DCAT.Catalog), is(true));
    assertThat(node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/")), is(true));
    // A schema that has no table in the catalog is left out
    assertThat(node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "EMPTY/")), is(false));
    assertThat(node.listProperties(DCTerms.hasPart).toList().size(), is(1));
    // The catalog contributor writes the catalog node alone, and no schema node
    assertThat(
        model.contains(model.getResource(BASE + "PUBLIC/"), null, (RDFNode) null), is(false));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(CatalogAnnotation.productName)))
            .getString(),
        is("Test Database"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(CatalogAnnotation.productVersion)))
            .getString(),
        is(Version.version().getProductVersion()));
  }

  @Test
  public void catalogNodeWithoutATitleAndNoTimestamp() {
    new CatalogContributor(contextFor(lightCatalog())).contribute();

    final Resource node = model.getResource(BASE);
    assertThat(node.hasProperty(RDFS.label), is(false));
    assertThat(node.hasProperty(DCTerms.title), is(false));
    assertThat(node.hasProperty(DCTerms.created), is(false));
    assertThat(node.hasProperty(DCTerms.modified), is(false));
    assertThat(node.isAnon(), is(false));
  }

  @Test
  public void namedSchemaHasItsTablesAsParts() {
    final LightTable books = table("PUBLIC", "BOOKS");
    final LightTable authors = table("PUBLIC", "AUTHORS");
    new SchemaContributor(contextFor(lightCatalog(books, authors)), books.getSchema()).contribute();

    final Resource node = model.getResource(BASE + "PUBLIC/");
    assertThat(node.getProperty(RDFS.label).getString(), is("PUBLIC"));
    assertThat(node.getProperty(DCTerms.title).getString(), is("PUBLIC"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier)))
            .getResource()
            .getURI(),
        is("urn:dbcatalog:v0:*:schema:*/PUBLIC"));
    assertThat(
        node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/BOOKS")), is(true));
    assertThat(
        node.hasProperty(DCTerms.hasPart, model.getResource(BASE + "PUBLIC/AUTHORS")), is(true));
    // The schema contributor writes the schema node alone, and no table shape
    assertThat(
        model.contains(model.getResource(BASE + "PUBLIC/BOOKS"), null, (RDFNode) null), is(false));
  }

  @Test
  public void schemaHasNoExactMatch() {
    final LightTable books = table("PUBLIC", "BOOKS");
    new SchemaContributor(contextFor(lightCatalog(books)), books.getSchema()).contribute();

    assertThat(model.getResource(BASE + "PUBLIC/").hasProperty(SKOS.exactMatch), is(false));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    context = contextFor(lightCatalog());
  }

  private ShapeContext contextFor(final Catalog catalog) {
    return new ShapeContext(
        catalog,
        model,
        new DirectMappingIris(BASE),
        new ShaclShapeIris(BASE),
        new IdentifierIris());
  }
}
