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
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.foreignKey;
import static schemacrawler.semantic.generate.MockMetadata.index;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.primaryKey;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.sql.JDBCType;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.ShaclValidator;
import org.apache.jena.shacl.Shapes;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.Table;
import schemacrawler.semantic.EnabledOnJava21;

@EnabledOnJava21
public class InverseLinkBuilderTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";
  private static final String AUTHORS = BASE + "PUBLIC/AUTHORS";
  private static final String LINK = BOOKS + "#ref-AUTHOR_ID";

  private Model model;
  private InverseLinkBuilder builder;
  private UniquenessBuilder uniqueness;
  private Table books;
  private Table authors;
  private Column authorId;

  @Test
  public void compositeKeyGivesOneUniqueInverseShape() {
    final Table lines = table("PUBLIC", "ORDER_LINES");
    final Table orders = table("PUBLIC", "ORDERS");
    final Column orderId = column(lines, "ORDER_ID", JDBCType.INTEGER, false);
    final Column lineNo = column(lines, "LINE_NO", JDBCType.INTEGER, false);
    final Column id = column(orders, "ID", JDBCType.INTEGER, false);
    final Column line = column(orders, "LINE", JDBCType.INTEGER, false);
    primaryKey(lines, "PK_LINES", orderId, lineNo);
    foreignKey(lines, "FK_LINES_ORDERS", orders, new Column[][] {{orderId, id}, {lineNo, line}});
    builder.build(List.of(lines, orders));

    final List<Resource> shapes = inverseShapes(BASE + "PUBLIC/ORDERS");
    assertThat(shapes.size(), is(1));
    assertThat(inverseOf(shapes.get(0)), is(BASE + "PUBLIC/ORDER_LINES#ref-ORDER_ID;LINE_NO"));
    assertThat(shapes.get(0).hasProperty(SHACLM.maxCount), is(true));
  }

  @Test
  public void plainForeignKeyTypesTheReferencingRowsAndHasNoMaxCount() {
    builder.build(List.of(books, authors));

    final List<Resource> shapes = inverseShapes(AUTHORS);
    assertThat(shapes.size(), is(1));
    final Resource shape = shapes.get(0);
    assertThat(shape.isAnon(), is(true));
    assertThat(shape.hasProperty(RDF.type, SHACLM.PropertyShape), is(true));
    assertThat(shape.getProperty(SHACLM.path).getObject().isAnon(), is(true));
    assertThat(inverseOf(shape), is(LINK));
    assertThat(shape.getProperty(SHACLM.class_).getResource().getURI(), is(BOOKS));
    assertThat(shape.hasProperty(SHACLM.maxCount), is(false));
    assertThat(shape.hasProperty(SHACLM.message), is(true));
    assertThat(inverseShapes(BOOKS).size(), is(0));
  }

  @Test
  public void referencedTableWithoutAShapeGetsNone() {
    builder.build(List.of(books));

    assertThat(model.contains(model.getResource(AUTHORS), null, (RDFNode) null), is(false));
    assertThat(model.contains(null, SHACLM.inversePath), is(false));
  }

  @Test
  public void selfReferenceGivesTheTableAnInverseShape() {
    final Column previous = column(books, "PREVIOUS_ID", JDBCType.INTEGER, true);
    final Column id = column(books, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_PREVIOUS", books, previous, id);
    builder.build(List.of(books));

    final List<Resource> shapes = inverseShapes(BOOKS);
    assertThat(shapes.size(), is(1));
    assertThat(inverseOf(shapes.get(0)), is(BOOKS + "#ref-PREVIOUS_ID"));
    assertThat(shapes.get(0).getProperty(SHACLM.class_).getResource().getURI(), is(BOOKS));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    final IdentifierAdapter identifiers = new IdentifierAdapter();
    uniqueness =
        new UniquenessBuilder(
            model, iris, identifiers, new KeyColumnBuilder(model, iris, identifiers));
    builder = new InverseLinkBuilder(model, iris, identifiers, uniqueness);
    books = table("PUBLIC", "BOOKS");
    authors = table("PUBLIC", "AUTHORS");
    authorId = column(books, "AUTHOR_ID", JDBCType.INTEGER, false);
    final Column id = column(authors, "ID", JDBCType.INTEGER, false);
    foreignKey(books, "FK_BOOKS_AUTHORS", authors, authorId, id);
  }

  @Test
  public void uniqueIndexOnTheForeignKeyColumnsLimitsTheInverseToOne() {
    index(books, "UQ_AUTHOR", true, authorId);
    builder.build(List.of(books, authors));

    final Resource shape = inverseShapes(AUTHORS).get(0);
    assertThat(shape.getProperty(SHACLM.maxCount).getInt(), is(1));
  }

  @Test
  public void validationReportsANodeOfAnotherTypeThatUsesTheLink() {
    builder.build(List.of(books, authors));
    final Resource authorsNode = model.getResource(AUTHORS);
    authorsNode.addProperty(RDF.type, RDFS.Class);
    authorsNode.addProperty(RDF.type, SHACLM.NodeShape);
    final Shapes shapes = Shapes.parse(model.getGraph());

    final Model data = model();
    final Resource author = data.createResource(AUTHORS + "/ID=1");
    author.addProperty(RDF.type, authorsNode);
    final Resource book = data.createResource(BOOKS + "/ID=1");
    book.addProperty(RDF.type, data.createResource(BOOKS));
    book.addProperty(data.createProperty(LINK), author);
    assertThat(ShaclValidator.get().validate(shapes, data.getGraph()).conforms(), is(true));

    final Resource other = data.createResource(BASE + "PUBLIC/OTHER/ID=1");
    other.addProperty(RDF.type, data.createResource(BASE + "PUBLIC/OTHER"));
    other.addProperty(data.createProperty(LINK), author);
    assertThat(ShaclValidator.get().validate(shapes, data.getGraph()).conforms(), is(false));
  }

  private String inverseOf(final Resource shape) {
    return shape
        .getProperty(SHACLM.path)
        .getResource()
        .getProperty(SHACLM.inversePath)
        .getResource()
        .getURI();
  }

  private List<Resource> inverseShapes(final String tableIri) {
    return model
        .listObjectsOfProperty(model.getResource(tableIri), SHACLM.property)
        .toList()
        .stream()
        .map(RDFNode::asResource)
        .toList();
  }
}
