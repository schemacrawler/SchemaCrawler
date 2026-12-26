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
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.column;
import static schemacrawler.semantic.generate.MockMetadata.index;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.primaryKey;
import static schemacrawler.semantic.generate.MockMetadata.table;

import java.sql.JDBCType;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Index;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ForeignKeyAnnotation;
import schemacrawler.semantic.annotations.KeyAnnotation;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightTable;

@EnabledOnJava21
public class KeyColumnContributorTest {

  private Model model;
  private KeyColumnContributor contributor;
  private LightTable table;

  @Test
  public void compositePrimaryKey() {
    final LightColumn orderId = column(table, "ORDER_ID", JDBCType.INTEGER, false);
    final LightColumn lineNo = column(table, "LINE_NO", JDBCType.INTEGER, false);
    final PrimaryKey key = primaryKey(table, "PK_LINES", orderId, lineNo);
    final Resource keyNode =
        model.createResource("urn:dbcatalog:v0:*:primary_key:*/PUBLIC/ORDER_LINES/PK_LINES");
    contributor.keyColumns(keyNode, key, List.of(orderId, lineNo));

    final List<RDFNode> nodes =
        model.listObjectsOfProperty(keyNode, sc(KeyAnnotation.keyColumn)).toList();
    assertThat(nodes.size(), is(2));
    final Resource first =
        model.getResource(
            "urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/ORDER_LINES/PK_LINES/ORDER_ID");
    final Resource second =
        model.getResource(
            "urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/ORDER_LINES/PK_LINES/LINE_NO");
    assertThat(nodes.contains(first), is(true));
    assertThat(nodes.contains(second), is(true));
    assertThat(first.getProperty(sc(KeyAnnotation.ordinal)).getInt(), is(1));
    assertThat(second.getProperty(sc(KeyAnnotation.ordinal)).getInt(), is(2));
    assertThat(
        first.getProperty(sc(KeyAnnotation.column)).getResource().getURI(),
        is(BASE + "PUBLIC/ORDER_LINES#ORDER_ID"));
    assertThat(first.hasProperty(sc(ForeignKeyAnnotation.references)), is(false));
    assertThat(first.getProperty(SHACLM.name).getString(), is("ORDER_ID"));
    assertThat(first.hasProperty(SHACLM.path), is(false));
    // The identifier carries the column name, and sc:ordinal carries the position
    assertThat(first.getURI().endsWith("/ORDER_ID"), is(true));
  }

  @Test
  public void keyWithoutANameGivesAnonymousNodes() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    final Index index = index(table, null, true, isbn);
    final Resource keyNode = model.createResource();
    contributor.keyColumns(keyNode, index, List.of(isbn));

    final RDFNode node = keyNode.getProperty(sc(KeyAnnotation.keyColumn)).getObject();
    assertThat(node.isAnon(), is(true));
    assertThat(node.isAnon() && !node.asResource().hasProperty(SHACLM.path), is(true));
    assertThat(node.toString(), not(""));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    contributor =
        new KeyColumnContributor(
            new ShapeContext(
                mock(Catalog.class),
                model,
                new DirectMappingIris(BASE),
                new ShaclShapeIris(BASE),
                new IdentifierIris()));
    table = table("PUBLIC", "ORDER_LINES");
  }

  @Test
  public void singleColumnUniqueIndex() {
    final LightColumn isbn = column(table, "ISBN", JDBCType.VARCHAR, true);
    final Index index = index(table, "UQ_IDX", true, isbn);
    final Resource keyNode =
        model.createResource("urn:dbcatalog:v0:*:index:*/PUBLIC/ORDER_LINES/UQ_IDX");
    contributor.keyColumns(keyNode, index, List.of(isbn));

    assertThat(
        model.contains(
            keyNode,
            sc(KeyAnnotation.keyColumn),
            model.getResource(
                "urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/ORDER_LINES/UQ_IDX/ISBN")),
        is(true));
  }

  private Property sc(final SemanticAnnotation term) {
    return model.createProperty(FacetIris.iri(term));
  }
}
