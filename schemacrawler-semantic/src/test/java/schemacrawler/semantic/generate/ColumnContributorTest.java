/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.primaryKey;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.sql.JDBCType;
import java.util.logging.Level;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ColumnAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class ColumnContributorTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";
  private static final String XSD = "http://www.w3.org/2001/XMLSchema#";

  private Model model;
  private ColumnContributor contributor;
  private Resource tableNode;
  private LightTable table;

  @Test
  public void booleanAnnotations() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, false);
    id.setAutoIncremented(true);
    id.setPartOfForeignKey(true);
    column(table, "NOTE", JDBCType.VARCHAR, true);
    contributor.contribute(table, tableNode);

    assertThat(bool(node("ID"), FacetIris.iri(ColumnAnnotation.nullable)), is(false));
    assertThat(bool(node("ID"), FacetIris.iri(ColumnAnnotation.autoIncremented)), is(true));
    assertThat(bool(node("ID"), FacetIris.iri(ColumnAnnotation.isSignificant)), is(true));
    assertThat(bool(node("NOTE"), FacetIris.iri(ColumnAnnotation.nullable)), is(true));
    assertThat(bool(node("NOTE"), FacetIris.iri(ColumnAnnotation.autoIncremented)), is(false));
    assertThat(bool(node("NOTE"), FacetIris.iri(ColumnAnnotation.isSignificant)), is(false));
  }

  @Test
  public void characterColumn() {
    final LightColumn title = column(table, "TITLE", JDBCType.VARCHAR, false);
    title.setSize(100);
    final LightColumn unbounded = column(table, "NOTES", JDBCType.VARCHAR, true);
    unbounded.setSize(Integer.MAX_VALUE);
    final LightColumn zero = column(table, "CODE", JDBCType.CHAR, true);
    zero.setSize(0);
    final LightColumn number = column(table, "PRICE", JDBCType.INTEGER, true);
    number.setSize(10);
    contributor.contribute(table, tableNode);

    assertThat(node("TITLE").getProperty(SHACLM.maxLength).getInt(), is(100));
    assertThat(
        node("TITLE").getProperty(SHACLM.datatype).getResource().getURI(), is(XSD + "string"));
    assertThat(node("NOTES").hasProperty(SHACLM.maxLength), is(false));
    assertThat(node("CODE").hasProperty(SHACLM.maxLength), is(false));
    assertThat(node("PRICE").hasProperty(SHACLM.maxLength), is(false));
    assertThat(node("TITLE").hasProperty(SHACLM.in), is(false));
  }

  @Test
  public void columnHasItsIdentifierAndNoExactMatch() {
    column(table, "TITLE", JDBCType.VARCHAR, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("TITLE");
    final Resource identifier = model.getResource("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/TITLE");
    final Property identifierProperty =
        model.createProperty(FacetIris.iri(ObjectAnnotation.identifier));
    assertThat(node.hasProperty(identifierProperty, identifier), is(true));
    assertThat(node.hasProperty(SKOS.exactMatch), is(false));
  }

  @Test
  public void columnIsPartOfItsTable() {
    column(table, "ID", JDBCType.INTEGER, false);
    contributor.contribute(table, tableNode);

    assertThat(node("ID").getProperty(DCTerms.isPartOf).getResource().getURI(), is(BOOKS));
  }

  @Test
  public void columnValuesAreLiterals() {
    column(table, "TITLE", JDBCType.VARCHAR, false);
    contributor.contribute(table, tableNode);

    assertThat(node("TITLE").hasProperty(SHACLM.nodeKind, SHACLM.Literal), is(true));
  }

  @Test
  public void countsAndOrdersAreIntegers() {
    column(table, "ID", JDBCType.INTEGER, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("ID");
    assertThat(
        node.getProperty(SHACLM.minCount).getLiteral().getDatatype(), is(XSDDatatype.XSDinteger));
    assertThat(
        node.getProperty(SHACLM.maxCount).getLiteral().getDatatype(), is(XSDDatatype.XSDinteger));
    assertThat(
        node.getProperty(SHACLM.order).getLiteral().getDatatype(), is(XSDDatatype.XSDinteger));
  }

  @Test
  public void defaultValueIsAPlainString() {
    final LightColumn created = column(table, "CREATED", JDBCType.TIMESTAMP, true);
    created.setDefaultValue("now()");
    column(table, "NO_DEFAULT", JDBCType.TIMESTAMP, true);
    contributor.contribute(table, tableNode);

    assertThat(node("CREATED").getProperty(SHACLM.defaultValue).getString(), is("now()"));
    assertThat(
        node("CREATED").getProperty(SHACLM.defaultValue).getLiteral().getDatatype(),
        is(XSDDatatype.XSDstring));
    assertThat(node("NO_DEFAULT").hasProperty(SHACLM.defaultValue), is(false));
    assertThat(node("NO_DEFAULT").hasProperty(SHACLM.description), is(false));
  }

  @Test
  public void enumeratedColumnHasAllowedValues() {
    table.addEnumeratedColumn("MOOD");
    contributor.contribute(table, tableNode);

    assertThat(
        model.getList(node("MOOD").getProperty(SHACLM.in).getResource()).asJavaList().stream()
            .map(value -> value.asLiteral().getString())
            .toList(),
        contains("VALUE1", "VALUE2"));
  }

  @Test
  public void nonAsciiColumn() {
    column(table, "TÍTULO", JDBCType.VARCHAR, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("TÍTULO");
    assertThat(node.hasProperty(SHACLM.path, model.getResource(BOOKS + "#TÍTULO")), is(true));
    assertThat(tableNode.hasProperty(SHACLM.property, node), is(true));
  }

  @Test
  public void noTargetClassIsWritten() {
    column(table, "ID", JDBCType.INTEGER, false);
    contributor.contribute(table, tableNode);
    assertThat(model.listStatements(null, SHACLM.targetClass, (RDFNode) null).hasNext(), is(false));
    assertThat(node("NOPE").hasProperty(SHACLM.path), is(false));
    assertThat(model.getProperty(node("NOPE"), SHACLM.path), is(nullValue()));
  }

  @Test
  public void notNullColumn() {
    column(table, "TITLE", JDBCType.VARCHAR, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("TITLE");
    assertThat(node.getProperty(SHACLM.minCount).getInt(), is(1));
    assertThat(node.hasProperty(SHACLM.message), is(false));
  }

  @Test
  public void nullableColumn() {
    column(table, "ID", JDBCType.INTEGER, false);
    column(table, "SUBTITLE", JDBCType.VARCHAR, true);
    contributor.contribute(table, tableNode);

    final Resource node = node("SUBTITLE");
    assertThat(node.hasProperty(RDF.type, SHACLM.PropertyShape), is(true));
    assertThat(node.hasProperty(SHACLM.path, model.getResource(BOOKS + "#SUBTITLE")), is(true));
    assertThat(tableNode.hasProperty(SHACLM.property, node), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("SUBTITLE"));
    assertThat(node.getProperty(SHACLM.order).getLiteral().getLexicalForm(), is("2"));
    assertThat(node.getProperty(SHACLM.maxCount).getInt(), is(1));
    assertThat(node.hasProperty(SHACLM.minCount), is(false));
    assertThat(node.isAnon(), is(false));
  }

  @Test
  public void numericColumn() {
    final LightColumn price = column(table, "PRICE", JDBCType.DECIMAL, true);
    price.setSize(10);
    price.setDecimalDigits(2);
    final LightColumn ratio = column(table, "RATIO", JDBCType.DOUBLE, true);
    ratio.setSize(53);
    contributor.contribute(table, tableNode);

    final Resource node = node("PRICE");
    assertThat(node.getProperty(SHACLM.datatype).getResource().getURI(), is(XSD + "decimal"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ColumnAnnotation.dataType)))
            .getString(),
        is("DECIMAL"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ColumnAnnotation.precision))).getInt(),
        is(10));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ColumnAnnotation.scale))).getInt(),
        is(2));
    assertThat(
        node("RATIO").hasProperty(model.createProperty(FacetIris.iri(ColumnAnnotation.scale))),
        is(false));
    assertThat(
        node("RATIO").getProperty(SHACLM.datatype).getResource().getURI(), is(XSD + "double"));
  }

  @Test
  public void objectTypeAndSchema() {
    column(table, "ID", JDBCType.INTEGER, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("ID");
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.objectType)))
            .getResource()
            .getURI(),
        is(FacetIris.iri(ConceptualObjectType.column)));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.schema))).getString(),
        is("PUBLIC"));
  }

  @Test
  public void parentAndNameAnnotations() {
    column(table, "ID", JDBCType.INTEGER, false);
    contributor.contribute(table, tableNode);

    final Resource node = node("ID");
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.parent)))
            .getResource()
            .getURI(),
        is(BOOKS));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.parentIdentifier)))
            .getResource()
            .getURI(),
        is("urn:dbcatalog:v0:*:table:*/PUBLIC/BOOKS"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.name))).getString(),
        is("ID"));
  }

  @Test
  public void primaryKeyColumnRequiresAValue() {
    final LightColumn id = column(table, "ID", JDBCType.INTEGER, true);
    primaryKey(table, "PK_BOOKS", id);
    contributor.contribute(table, tableNode);

    assertThat(node("ID").getProperty(SHACLM.minCount).getInt(), is(1));
  }

  @Test
  public void remarksIdentifierAndFullName() {
    final LightColumn title = column(table, "TITLE", JDBCType.VARCHAR, false);
    title.setRemarks("The title");
    contributor.contribute(table, tableNode);

    final Resource node = node("TITLE");
    assertThat(node.getProperty(SHACLM.description).getString(), is("The title"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.fullName)))
            .getString(),
        is("PUBLIC.BOOKS.TITLE"));
    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier)))
            .getResource()
            .getURI(),
        is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/TITLE"));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    final DirectMappingIris iris = new DirectMappingIris(BASE);
    contributor =
        new ColumnContributor(
            new ShapeContext(
                mock(Catalog.class), model, iris, new ShaclShapeIris(BASE), new IdentifierIris()));
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BOOKS);
  }

  @Test
  @CaptureLogs
  public void unmappedTypeLogsAWarning(final CapturedLogs logs) {
    column(table, "PAYLOAD", JDBCType.OTHER, true);
    column(table, "TITLE", JDBCType.VARCHAR, true);
    contributor.contribute(table, tableNode);

    assertThat(
        node("PAYLOAD").getProperty(SHACLM.datatype).getResource().getURI(), is(XSD + "string"));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS.PAYLOAD"), is(true));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS.TITLE"), is(false));
  }

  private boolean bool(final Resource node, final String term) {
    return node.getProperty(model.createProperty(term)).getBoolean();
  }

  private Resource node(final String column) {
    return model.getResource(BOOKS + "#shape:" + column);
  }
}
