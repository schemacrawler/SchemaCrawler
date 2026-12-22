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
import static schemacrawler.semantic.generate.MockMetadata.foreignKey;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.partialTable;
import static schemacrawler.semantic.generate.MockMetadata.primaryKey;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.sql.JDBCType;
import java.util.List;
import java.util.logging.Level;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.ForeignKeyDeferrability;
import schemacrawler.schema.ForeignKeyUpdateRule;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ForeignKeyAnnotation;
import schemacrawler.semantic.annotations.KeyAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightForeignKey;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class ForeignKeyContributorTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";
  private static final String AUTHORS = BASE + "PUBLIC/AUTHORS";

  private Model model;
  private ForeignKeyContributor contributor;
  private Resource tableNode;
  private LightTable books;
  private LightTable authors;

  @Test
  public void compositeKeyIsOneLinkWithOrderedPairs() {
    final LightTable lines = table("PUBLIC", "ORDER_LINES");
    final LightTable orders = table("PUBLIC", "ORDERS");
    final LightColumn orderId = column(lines, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(lines, "LINE_NO", JDBCType.INTEGER, false);
    final LightColumn id = column(orders, "ID", JDBCType.INTEGER, false);
    final LightColumn line = column(orders, "LINE", JDBCType.INTEGER, false);
    foreignKey(lines, "FK_LINES_ORDERS", orders, new Column[][] {{orderId, id}, {lineNo, line}});
    final Resource linesNode = model.createResource(BASE + "PUBLIC/ORDER_LINES");
    contributor.contribute(lines, linesNode);

    final String link = "urn:dbcatalog:v1:_:foreign_key:_/PUBLIC/ORDER_LINES/FK_LINES_ORDERS";
    assertThat(model.listObjectsOfProperty(linesNode, SHACLM.property).toList().size(), is(1));
    final Resource node = model.getResource(link);
    assertThat(
        node.getProperty(SHACLM.path).getResource().getURI(),
        is(BASE + "PUBLIC/ORDER_LINES#ref-ORDER_ID;LINE_NO"));
    final List<RDFNode> pairs =
        model.listObjectsOfProperty(node, sc(KeyAnnotation.keyColumn)).toList();
    assertThat(pairs.size(), is(2));

    final Resource pair1 =
        model.getResource(
            "urn:dbcatalog:v1:_:foreign_key:key_column:_/PUBLIC/ORDER_LINES/FK_LINES_ORDERS/"
                + "ORDER_ID");
    final Resource pair2 =
        model.getResource(
            "urn:dbcatalog:v1:_:foreign_key:key_column:_/PUBLIC/ORDER_LINES/"
                + "FK_LINES_ORDERS/LINE_NO");
    assertThat(pairs.contains(pair1), is(true));
    assertThat(pairs.contains(pair2), is(true));
    assertThat(pair1.getProperty(SHACLM.name).getString(), is("ORDER_ID"));
    assertThat(pair1.getProperty(RDFS.label).getString(), is("ORDER_ID"));
    assertThat(pair1.getProperty(sc(KeyAnnotation.ordinal)).getInt(), is(1));
    assertThat(
        pair1.getProperty(sc(KeyAnnotation.column)).getResource().getURI(),
        is(BASE + "PUBLIC/ORDER_LINES#ORDER_ID"));
    assertThat(
        pair1.getProperty(sc(ForeignKeyAnnotation.references)).getResource().getURI(),
        is(BASE + "PUBLIC/ORDERS#ID"));
    assertThat(
        pair2.getProperty(sc(ForeignKeyAnnotation.references)).getResource().getURI(),
        is(BASE + "PUBLIC/ORDERS#LINE"));
    assertThat(pair1.hasProperty(SHACLM.path), is(false));
    assertThat(pair2.hasProperty(SHACLM.path), is(false));
  }

  @Test
  public void linkHasItsIdentifierAndNoExactMatch() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    contributor.contribute(books, tableNode);

    final Resource identifier = link("FK_BOOKS_AUTHORS");
    final Resource node = link("FK_BOOKS_AUTHORS");
    assertThat(node.hasProperty(sc(ObjectAnnotation.identifier), identifier), is(true));
    assertThat(node.hasProperty(SKOS.exactMatch), is(false));
  }

  @Test
  public void linkShapedByKeysToTablesWithAndWithoutAPrimaryKeyAllowsBothNodeKinds() {
    final LightTable editors = table("PUBLIC", "EDITORS");
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    final LightColumn editorsId = column(editors, "ID", JDBCType.INTEGER, false);
    primaryKey(authors, "PK_AUTHORS", id);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    foreignKey(books, "FK_BOOKS_EDITORS", editors, authorId, editorsId);
    contributor.contribute(books, tableNode);

    assertThat(
        link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.nodeKind, SHACLM.BlankNodeOrIRI), is(true));
  }

  @Test
  public void linkToATableThatIsNotFullyLoadedAllowsBothNodeKinds() {
    final LightTable excluded = partialTable("PUBLIC", "EXCLUDED");
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(excluded, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_EXCLUDED", excluded, authorId, id);
    contributor.contribute(books, tableNode);

    final Resource node = link("FK_BOOKS_EXCLUDED");
    assertThat(node.hasProperty(SHACLM.nodeKind, SHACLM.BlankNodeOrIRI), is(true));
    assertThat(
        node.getProperty(SHACLM.class_).getResource().getURI(), is(BASE + "PUBLIC/EXCLUDED"));
  }

  @Test
  public void linkToATableWithAKeyAndOneThatIsNotFullyLoadedAllowsBothNodeKinds() {
    final LightTable excluded = partialTable("PUBLIC", "EXCLUDED");
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    final LightColumn excludedId = column(excluded, "ID", JDBCType.INTEGER, false);
    primaryKey(authors, "PK_AUTHORS", id);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    foreignKey(books, "FK_BOOKS_EXCLUDED", excluded, authorId, excludedId);
    contributor.contribute(books, tableNode);

    assertThat(
        link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.nodeKind, SHACLM.BlankNodeOrIRI), is(true));
  }

  @Test
  public void linkToATableWithAPrimaryKeyHasIriValues() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    primaryKey(authors, "PK_AUTHORS", id);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    contributor.contribute(books, tableNode);

    assertThat(link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.nodeKind, SHACLM.IRI), is(true));
  }

  @Test
  public void linkToATableWithoutAPrimaryKeyHasBlankNodeValues() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    contributor.contribute(books, tableNode);

    assertThat(link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.nodeKind, SHACLM.BlankNode), is(true));
  }

  @Test
  public void linkToTablesThatAreNotFullyLoadedAndHaveNoKeyAllowsBothNodeKinds() {
    final LightTable excluded = partialTable("PUBLIC", "EXCLUDED");
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    final LightColumn excludedId = column(excluded, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    foreignKey(books, "FK_BOOKS_EXCLUDED", excluded, authorId, excludedId);
    contributor.contribute(books, tableNode);

    assertThat(
        link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.nodeKind, SHACLM.BlankNodeOrIRI), is(true));
  }

  @Test
  @CaptureLogs
  public void namelessForeignKeyHasAnAnonymousShapeAndPairs(final CapturedLogs logs) {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, null, authors, authorId, id);
    contributor.contribute(books, tableNode);

    final Resource node = onlyLink();
    assertThat(node.isAnon(), is(true));
    assertThat(
        node.hasProperty(SHACLM.path, model.getResource(BOOKS + "#ref-AUTHOR_ID")), is(true));
    assertThat(node.hasProperty(RDF.type, SHACLM.PropertyShape), is(true));
    assertThat(node.hasProperty(SHACLM.name), is(false));
    assertThat(node.hasProperty(sc(ObjectAnnotation.identifier)), is(false));
    final RDFNode pair = node.getProperty(sc(KeyAnnotation.keyColumn)).getObject();
    assertThat(pair.isAnon(), is(true));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  public void nullableColumnGivesNoMinCount() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, true);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    contributor.contribute(books, tableNode);

    assertThat(link("FK_BOOKS_AUTHORS").hasProperty(SHACLM.minCount), is(false));
  }

  @Test
  public void objectTypeAndSchemaEvenWithoutAName() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, null, authors, authorId, id);
    contributor.contribute(books, tableNode);

    final Resource node = onlyLink();
    assertThat(
        node.getProperty(sc(ObjectAnnotation.objectType)).getResource().getURI(),
        is(FacetIRIs.iri(ConceptualObjectType.foreign_key)));
    assertThat(node.getProperty(sc(ObjectAnnotation.schema)).getString(), is("PUBLIC"));
    assertThat(node.getProperty(sc(ObjectAnnotation.parent)).getResource().getURI(), is(BOOKS));
    // No name, so no name, full name or identifier
    assertThat(node.hasProperty(sc(ObjectAnnotation.name)), is(false));
    assertThat(node.hasProperty(sc(ObjectAnnotation.fullName)), is(false));
  }

  @Test
  public void partiallyNullableCompositeKeyHasNoMinCount() {
    final LightTable lines = table("PUBLIC", "ORDER_LINES");
    final LightTable orders = table("PUBLIC", "ORDERS");
    final LightColumn orderId = column(lines, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(lines, "LINE_NO", JDBCType.INTEGER, true);
    final LightColumn id = column(orders, "ID", JDBCType.INTEGER, false);
    final LightColumn line = column(orders, "LINE", JDBCType.INTEGER, false);
    foreignKey(lines, "FK", orders, new Column[][] {{orderId, id}, {lineNo, line}});
    contributor.contribute(lines, model.createResource(BASE + "PUBLIC/ORDER_LINES"));

    assertThat(
        model
            .getResource("urn:dbcatalog:v1:_:foreign_key:_/PUBLIC/ORDER_LINES/FK")
            .hasProperty(SHACLM.minCount),
        is(false));
  }

  @Test
  public void referencedTableOutsideTheProjectionKeepsItsClass() {
    // The referenced table is not part of any catalog here, only of the foreign key
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightTable elsewhere = table("OTHER", "PEOPLE");
    final LightColumn id = column(elsewhere, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_PEOPLE", elsewhere, authorId, id);
    contributor.contribute(books, tableNode);

    assertThat(
        link("FK_BOOKS_PEOPLE").getProperty(SHACLM.class_).getResource().getURI(),
        is(BASE + "OTHER/PEOPLE"));
  }

  @Test
  @CaptureLogs
  public void sameColumnsToDifferentTablesShareOneLinkWithoutAClass(final CapturedLogs logs) {
    final LightTable editors = table("PUBLIC", "EDITORS");
    final LightColumn personId = column(books, "PERSON_ID", JDBCType.INTEGER, false);
    final LightColumn authorKey = column(authors, "ID", JDBCType.INTEGER, false);
    final LightColumn editorKey = column(editors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_A", authors, personId, authorKey);
    foreignKey(books, "FK_B", editors, personId, editorKey);
    contributor.contribute(books, tableNode);

    assertThat(model.listObjectsOfProperty(tableNode, SHACLM.property).toList().size(), is(1));
    final Resource node = link("FK_A");
    assertThat(
        node.hasProperty(SHACLM.path, model.getResource(BOOKS + "#ref-PERSON_ID")), is(true));
    assertThat(node.hasProperty(SHACLM.class_), is(false));
    assertThat(node.listProperties(SHACLM.name).toList().size(), is(2));
    assertThat(node.listProperties(sc(ObjectAnnotation.identifier)).toList().size(), is(2));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  public void sameColumnsToTheSameTableKeepTheClass() {
    final LightColumn personId = column(books, "PERSON_ID", JDBCType.INTEGER, false);
    final LightColumn authorKey = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_A", authors, personId, authorKey);
    foreignKey(books, "FK_B", authors, personId, authorKey);
    contributor.contribute(books, tableNode);

    assertThat(link("FK_A").getProperty(SHACLM.class_).getResource().getURI(), is(AUTHORS));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    final ShapeContext context =
        new ShapeContext(mock(Catalog.class), model, iris, new IdentifierAdapter());
    contributor = new ForeignKeyContributor(context, new KeyColumnContributor(context));
    books = table("PUBLIC", "BOOKS");
    authors = table("PUBLIC", "AUTHORS");
    tableNode = model.createResource(BOOKS);
  }

  @Test
  public void singleColumnForeignKey() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    final LightForeignKey fk = foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
    fk.setDeleteRule(ForeignKeyUpdateRule.cascade);
    fk.setUpdateRule(ForeignKeyUpdateRule.unknown);
    fk.setDeferrability(ForeignKeyDeferrability.keyNotDeferrable);
    contributor.contribute(books, tableNode);

    final Resource node = link("FK_BOOKS_AUTHORS");
    assertThat(tableNode.hasProperty(SHACLM.property, node), is(true));
    assertThat(node.hasProperty(RDF.type, SHACLM.PropertyShape), is(true));
    assertThat(
        node.hasProperty(SHACLM.path, model.getResource(BOOKS + "#ref-AUTHOR_ID")), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("FK_BOOKS_AUTHORS"));
    assertThat(node.getProperty(RDFS.label).getString(), is("FK_BOOKS_AUTHORS"));
    assertThat(node.getProperty(SHACLM.class_).getResource().getURI(), is(AUTHORS));
    assertThat(node.getProperty(SHACLM.maxCount).getInt(), is(1));
    assertThat(node.getProperty(SHACLM.minCount).getInt(), is(1));
    assertThat(node.hasProperty(SHACLM.message), is(false));
    assertThat(
        node.getProperty(sc(ObjectAnnotation.identifier)).getResource().getURI(),
        is("urn:dbcatalog:v1:_:foreign_key:_/PUBLIC/BOOKS/FK_BOOKS_AUTHORS"));
    assertThat(node.getProperty(sc(ForeignKeyAnnotation.deleteRule)).getString(), is("cascade"));
    assertThat(node.hasProperty(sc(ForeignKeyAnnotation.updateRule)), is(false));
    assertThat(
        node.getProperty(sc(ForeignKeyAnnotation.deferrability)).getString(), is("not deferrable"));
  }

  @Test
  public void slashInTheForeignKeyNameIsEncodedInPairIdentifiers() {
    final LightColumn authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final LightColumn id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "A/1", authors, authorId, id);
    contributor.contribute(books, tableNode);

    assertThat(
        model.contains(
            link("A%2F1"),
            sc(KeyAnnotation.keyColumn),
            model.getResource(
                "urn:dbcatalog:v1:_:foreign_key:key_column:_/PUBLIC/BOOKS/A%2F1/AUTHOR_ID")),
        is(true));
  }

  private Resource link(final String foreignKey) {
    return model.getResource("urn:dbcatalog:v1:_:foreign_key:_/PUBLIC/BOOKS/" + foreignKey);
  }

  private Resource onlyLink() {
    return tableNode.getProperty(SHACLM.property).getResource();
  }

  private Property sc(final SemanticAnnotation term) {
    return model.createProperty(FacetIRIs.iri(term));
  }
}
