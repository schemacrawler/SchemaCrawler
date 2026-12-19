/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.SKOS;
import org.junit.jupiter.api.Test;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.ConceptualObjectType;

@EnabledOnJava21
public class ConceptSchemeBuilderTest {

  @Test
  public void buildsTheConceptSchemeInFreshModels() {
    final Model first = new ConceptSchemeBuilder().build();
    final Model second = new ConceptSchemeBuilder().build();

    assertThat(first == second, is(false));
    assertThat(first.listResourcesWithProperty(RDF.type, SKOS.Concept).toList(), hasSize(14));
    assertThat(
        first.contains(
            first.createResource(ConceptualObjectType.NAMESPACE), RDF.type, SKOS.ConceptScheme),
        is(true));
    assertThat(
        first.getNsPrefixURI(ConceptualObjectType.PREFIX), is(ConceptualObjectType.NAMESPACE));

    final Resource marker = first.createResource("urn:test:marker");
    final Resource markerType = first.createResource("urn:test:type");
    first.add(marker, RDF.type, markerType);
    assertThat(second.contains(marker, RDF.type, markerType), is(false));
  }
}
