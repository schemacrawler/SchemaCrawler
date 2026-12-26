/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.index;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.primaryKey;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.semantic.generate.MockMetadata.tableConstraint;

import java.sql.JDBCType;
import java.util.List;
import java.util.logging.Level;
import org.apache.jena.query.QueryFactory;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.IndexAnnotation;
import schemacrawler.semantic.annotations.KeyAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class UniquenessContributorTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";

  private static Resource constraint(final RDFNode node) {
    return node.asResource();
  }

  private Model model;
  private UniquenessContributor contributor;
  private Resource tableNode;

  private LightTable table;

  @Test
  public void compositeUniqueConstraint() {
    final LightColumn orderId = column(table, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(table, "LINE_NO", JDBCType.INTEGER, false);
    tableConstraint(table, "UQ_LINES", TableConstraintType.unique, null, orderId, lineNo);
    contributor.contribute(table, tableNode);

    final Resource node = constraint(constraints().get(0));
    assertThat(constraints().size(), is(1));
    assertThat(node.getURI(), is(BOOKS + "#unique:ORDER_ID;LINE_NO"));
    assertThat(identifierOf(node), is("urn:dbcatalog:v0:*:unique_key:*/PUBLIC/BOOKS/UQ_LINES"));
    final String query = node.getProperty(SHACLM.select).getString();
    assertThat(query, containsString("#ORDER_ID> ?v1"));
    assertThat(query, containsString("#LINE_NO> ?v2"));
    assertThat(
        model
            .listObjectsOfProperty(
                node, model.createProperty(FacetIris.iri(KeyAnnotation.keyColumn)))
            .toList()
            .size(),
        is(2));
  }

  @Test
  public void hostileColumnNameCannotBreakOutOfTheIriBrackets() {
    final LightColumn hostile = column(table, "a> . } # \"x\" \\ b", JDBCType.VARCHAR, false);
    primaryKey(table, "PK_BOOKS", hostile);
    contributor.contribute(table, tableNode);

    final Resource node = constraint(constraints().get(0));
    final String query = node.getProperty(SHACLM.select).getString();
    assertThat(query, not(containsString("a> .")));
    assertThat(query, containsString("#a%3E%20.%20%7D%20%23%20%22x%22%20%5C%20b>"));
    QueryFactory.create(query.replace("$this", "?this"));
  }

  @Test
  public void keyShapeHasItsIdentifierAndNoExactMatch() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, false);
    primaryKey(table, "PK_BOOKS", id);
    contributor.contribute(table, tableNode);

    final Resource node = model.getResource(BOOKS + "#unique:ID");
    final Property identifier = model.createProperty(FacetIris.iri(ObjectAnnotation.identifier));
    assertThat(identifierOf(node), is("urn:dbcatalog:v0:*:primary_key:*/PUBLIC/BOOKS/PK_BOOKS"));
    assertThat(node.hasProperty(identifier, node), is(false));
    assertThat(node.hasProperty(SKOS.exactMatch), is(false));
  }

  @Test
  @CaptureLogs
  public void namelessWinningKeyHasNoIdentifierAndALaterKeyDoesNotReplaceIt(
      final CapturedLogs logs) {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    index(table, null, true, isbn);
    index(table, "UQ_LATER", true, isbn);
    contributor.contribute(table, tableNode);

    assertThat(constraints().size(), is(1));
    final Resource node = constraint(constraints().get(0));
    assertThat(node.getURI(), is(BOOKS + "#unique:ISBN"));
    assertThat(
        node.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier))),
        is(false));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  public void nonUniqueIndexTableWithoutKeysAndNullableColumn() {
    final LightColumn title = column(table, "TITLE", JDBCType.VARCHAR, true);
    index(table, "IDX_TITLE", false, title);
    contributor.contribute(table, tableNode);
    assertThat(constraints().isEmpty(), is(true));
  }

  @Test
  public void objectTypeAndSchema() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, false);
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    primaryKey(table, "PK_BOOKS", id);
    index(table, "UQ_ISBN_IDX", true, isbn);
    contributor.contribute(table, tableNode);

    final Property typeName = model.createProperty(FacetIris.iri(ObjectAnnotation.objectType));
    final Property schema = model.createProperty(FacetIris.iri(ObjectAnnotation.schema));
    final Resource pk = model.getResource(BOOKS + "#unique:ID");
    final Resource idx = model.getResource(BOOKS + "#unique:ISBN");
    assertThat(
        pk.getProperty(typeName).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.primary_key)));
    assertThat(
        idx.getProperty(typeName).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.index)));
    assertThat(pk.getProperty(schema).getString(), is("PUBLIC"));
    assertThat(idx.getProperty(schema).getString(), is("PUBLIC"));
  }

  @Test
  public void primaryKeyWinsOverDuplicateDefinitions() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, false);
    primaryKey(table, "PK_BOOKS", id);
    tableConstraint(table, "UQ_ID", TableConstraintType.unique, null, id);
    index(table, "IDX_ID", true, id);
    contributor.contribute(table, tableNode);

    assertThat(constraints().size(), is(1));
    assertThat(constraint(constraints().get(0)).getURI(), is(BOOKS + "#unique:ID"));
    assertThat(
        identifierOf(constraint(constraints().get(0))),
        is("urn:dbcatalog:v0:*:primary_key:*/PUBLIC/BOOKS/PK_BOOKS"));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    final ShapeContext context =
        new ShapeContext(
            mock(Catalog.class), model, iris, new ShaclShapeIris(BASE), new IdentifierIris());
    contributor = new UniquenessContributor(context, new KeyColumnContributor(context));
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BOOKS);
  }

  @Test
  public void singleColumnPrimaryKey() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, false);
    primaryKey(table, "PK_BOOKS", id);
    contributor.contribute(table, tableNode);

    final Resource node = model.getResource(BOOKS + "#unique:ID");
    assertThat(constraints(), is(List.of(node)));
    assertThat(node.hasProperty(RDF.type, SHACLM.SPARQLConstraint), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("PK_BOOKS"));
    assertThat(node.getProperty(RDFS.label).getString(), is("PK_BOOKS"));
    assertThat(node.hasProperty(SHACLM.message), is(false));
    final String query = node.getProperty(SHACLM.select).getString();
    assertThat(query, containsString("$this <" + BOOKS + "#ID> ?v1"));
    assertThat(query, containsString("?other a <" + BOOKS + ">"));
    assertThat(query, containsString("FILTER ( ?other != $this )"));
    // The query must parse as SPARQL once $this is read as a variable
    QueryFactory.create(query.replace("$this", "?this"));
  }

  @Test
  public void uniqueConstraintHasNoIndexType() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    tableConstraint(table, "UQ_BOOKS_ISBN", TableConstraintType.unique, null, isbn);
    contributor.contribute(table, tableNode);

    assertThat(
        model
            .getResource(BOOKS + "#unique:ISBN")
            .hasProperty(model.createProperty(FacetIris.iri(IndexAnnotation.indexType))),
        is(false));
  }

  @Test
  public void uniqueConstraintIsVisitedBeforeAUniqueIndex() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    index(table, null, true, isbn);
    tableConstraint(table, "UQ_ISBN", TableConstraintType.unique, null, isbn);
    contributor.contribute(table, tableNode);

    assertThat(constraints().size(), is(1));
    assertThat(constraint(constraints().get(0)).getURI(), is(BOOKS + "#unique:ISBN"));
    assertThat(
        identifierOf(constraint(constraints().get(0))),
        is("urn:dbcatalog:v0:*:unique_key:*/PUBLIC/BOOKS/UQ_ISBN"));
  }

  @Test
  public void uniqueConstraintWinsOverBackingIndexOfTheSameName() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    tableConstraint(table, "UQ_BOOKS_ISBN", TableConstraintType.unique, null, isbn);
    index(table, "UQ_BOOKS_ISBN", true, isbn);
    contributor.contribute(table, tableNode);

    assertThat(constraints().size(), is(1));
    assertThat(constraint(constraints().get(0)).getURI(), is(BOOKS + "#unique:ISBN"));
    assertThat(
        identifierOf(constraint(constraints().get(0))),
        is("urn:dbcatalog:v0:*:unique_key:*/PUBLIC/BOOKS/UQ_BOOKS_ISBN"));
  }

  @Test
  public void uniqueIndex() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    index(table, "UQ_BOOKS_ISBN_IDX", true, isbn);
    contributor.contribute(table, tableNode);

    assertThat(constraint(constraints().get(0)).getURI(), is(BOOKS + "#unique:ISBN"));
    assertThat(
        identifierOf(constraint(constraints().get(0))),
        is("urn:dbcatalog:v0:*:index:*/PUBLIC/BOOKS/UQ_BOOKS_ISBN_IDX"));
    assertThat(
        model.contains(
            model.getResource(
                "urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/BOOKS/UQ_BOOKS_ISBN_IDX/ISBN"),
            model.createProperty(FacetIris.iri(KeyAnnotation.column)),
            model.getResource(BOOKS + "#ISBN")),
        is(true));
    assertThat(
        model
            .getResource(BOOKS + "#unique:ISBN")
            .getProperty(model.createProperty(FacetIris.iri(IndexAnnotation.indexType)))
            .getString(),
        is("hashed"));
    assertThat(
        model
            .getResource(BOOKS + "#unique:ISBN")
            .getProperty(DCTerms.isPartOf)
            .getResource()
            .getURI(),
        is(BOOKS));
  }

  private List<RDFNode> constraints() {
    return model.listObjectsOfProperty(tableNode, SHACLM.sparql).toList();
  }

  private String identifierOf(final Resource node) {
    return node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier)))
        .getResource()
        .getURI();
  }
}
