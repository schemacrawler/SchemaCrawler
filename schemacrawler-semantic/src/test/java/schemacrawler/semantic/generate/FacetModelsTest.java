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

import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.vocabulary.XSD;
import org.junit.jupiter.api.Test;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import schemacrawler.semantic.datatype.XsdType;

@EnabledOnJava21
public class FacetModelsTest {

  @Test
  public void newModelDeclaresTheNinePrefixes() {
    final Map<String, String> prefixes = FacetModels.newModel().getNsPrefixMap();

    assertThat(prefixes.size(), is(9));
    assertThat(prefixes.get("sh"), is("http://www.w3.org/ns/shacl#"));
    assertThat(prefixes.get("dcterms"), is("http://purl.org/dc/terms/"));
    assertThat(prefixes.get("dcat"), is("http://www.w3.org/ns/dcat#"));
    assertThat(prefixes.get("owl"), is("http://www.w3.org/2002/07/owl#"));
    assertThat(prefixes.get("skos"), is("http://www.w3.org/2004/02/skos/core#"));
    assertThat(prefixes.get("rdfs"), is("http://www.w3.org/2000/01/rdf-schema#"));
    assertThat(prefixes.get(SemanticAnnotation.PREFIX), is(SemanticAnnotation.NAMESPACE));
    assertThat(prefixes.get(ConceptualObjectType.PREFIX), is(ConceptualObjectType.NAMESPACE));
  }

  @Test
  public void xsdNamespaceMatchesJena() {
    final Model model = FacetModels.newModel();

    assertThat(model.getNsPrefixURI("xsd"), is(XSD.NS));
    assertThat(XsdType.string.iri(), is(XSD.NS + "string"));
  }
}
