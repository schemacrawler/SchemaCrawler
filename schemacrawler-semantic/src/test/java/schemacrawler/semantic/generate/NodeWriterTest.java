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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.test.utility.crawl.LightTable;

@EnabledOnJava21
public class NodeWriterTest {

  private Model model;
  private IdentifierIris identifiers;
  private DirectMappingIris iris;
  private NodeWriter nodeWriter;
  private Resource node;

  @Test
  public void addAnnotationsOfATable() {
    final LightTable table = table("PUBLIC", "BOOKS");

    nodeWriter.addAnnotations(node, table);

    assertThat(
        node.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.name))), is(true));
    assertThat(
        node.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.objectType))),
        is(true));
  }

  @Test
  public void addCodeIdentifierOnlyForCodeNames() {
    final var codeIdentifier = model.createProperty(SHACLM.NS, "codeIdentifier");

    nodeWriter.addCodeIdentifier(node, "BOOKS");
    assertThat(node.getProperty(codeIdentifier).getString(), is("BOOKS"));

    final Resource other = model.createResource(BASE + "other");
    nodeWriter.addCodeIdentifier(other, "BOOK TITLES");
    nodeWriter.addCodeIdentifier(other, null);
    assertThat(other.hasProperty(codeIdentifier), is(false));
  }

  @Test
  public void addIdentifierAddsNoExactMatch() {
    final LightTable table = table("PUBLIC", "BOOKS");
    final var identifier = identifiers.ofDatabaseObject(table).orElseThrow();

    nodeWriter.addIdentifier(node, identifier);

    assertThat(
        node.hasProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.identifier))),
        is(true));
    assertThat(node.hasProperty(SKOS.exactMatch), is(false));
  }

  @Test
  public void addNameAndLabelSkipsBlankNames() {
    nodeWriter.addNameAndLabel(node, "BOOKS");
    assertThat(node.getProperty(SHACLM.name).getString(), is("BOOKS"));
    assertThat(node.getProperty(RDFS.label).getString(), is("BOOKS"));

    final Resource other = model.createResource(BASE + "other");
    nodeWriter.addNameAndLabel(other, "  ");
    assertThat(other.hasProperty(RDFS.label), is(false));
  }

  @Test
  public void addObjectTypeLinksTheConcept() {
    nodeWriter.addObjectType(node, ConceptualObjectType.table);

    assertThat(
        node.getProperty(model.createProperty(FacetIris.iri(ObjectAnnotation.objectType)))
            .getResource()
            .getURI(),
        is(FacetIris.iri(ConceptualObjectType.table)));
  }

  @Test
  public void addStringSkipsBlankValues() {
    nodeWriter.addString(node, RDFS.comment, "Books");
    nodeWriter.addString(node, RDFS.label, " ");
    nodeWriter.addString(node, RDFS.seeAlso, null);

    assertThat(node.getProperty(RDFS.comment).getString(), is("Books"));
    assertThat(node.hasProperty(RDFS.label), is(false));
    assertThat(node.hasProperty(RDFS.seeAlso), is(false));
  }

  @Test
  public void identifiedOrAnonymousUsesTheIdentifier() {
    final LightTable table = table("PUBLIC", "BOOKS");

    final Resource identified = nodeWriter.identifiedOrAnonymous(table);

    assertThat(identified.isAnon(), is(false));
  }

  @Test
  public void integerIsAnXsdInteger() {
    final Literal literal = nodeWriter.integer(3);

    assertThat(literal.getLexicalForm(), is("3"));
    assertThat(literal.getDatatypeURI(), is("http://www.w3.org/2001/XMLSchema#integer"));
  }

  @Test
  public void rejectsMissingArguments() {
    assertThrows(NullPointerException.class, () -> new NodeWriter(null));
    assertThrows(
        NullPointerException.class, () -> nodeWriter.addAnnotations(null, table("P", "T")));
    assertThrows(NullPointerException.class, () -> nodeWriter.addAnnotations(node, null));
    assertThrows(NullPointerException.class, () -> nodeWriter.addCodeIdentifier(null, "A"));
    assertThrows(NullPointerException.class, () -> nodeWriter.addObjectType(node, null));
    assertThrows(NullPointerException.class, () -> nodeWriter.addString(null, RDFS.label, "A"));
    assertThrows(NullPointerException.class, () -> nodeWriter.addString(node, null, "A"));
    assertThrows(NullPointerException.class, () -> nodeWriter.resource(null));
    assertThrows(NullPointerException.class, () -> nodeWriter.sc(null));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    iris = new DirectMappingIris(BASE);
    identifiers = new IdentifierIris();
    nodeWriter =
        new NodeWriter(
            new ShapeContext(lightCatalog(), model, iris, new ShaclShapeIris(BASE), identifiers));
    node = model.createResource(BASE + "node");
  }
}
