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
import static org.hamcrest.Matchers.startsWith;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.semantic.annotations.CatalogAnnotation;
import schemacrawler.semantic.annotations.CheckConstraintAnnotation;
import schemacrawler.semantic.annotations.ColumnAnnotation;
import schemacrawler.semantic.annotations.ForeignKeyAnnotation;
import schemacrawler.semantic.annotations.IndexAnnotation;
import schemacrawler.semantic.annotations.KeyAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import schemacrawler.semantic.annotations.TableAnnotation;
import schemacrawler.semantic.annotations.TriggerAnnotation;

public class FacetIRIsTest {

  private static List<SemanticAnnotation<?>> allAnnotations() {
    return Stream.<SemanticAnnotation<?>[]>of(
            ObjectAnnotation.values(),
            CatalogAnnotation.values(),
            TableAnnotation.values(),
            ColumnAnnotation.values(),
            KeyAnnotation.values(),
            IndexAnnotation.values(),
            ForeignKeyAnnotation.values(),
            CheckConstraintAnnotation.values(),
            TriggerAnnotation.values())
        .flatMap(Stream::of)
        .toList();
  }

  @Test
  public void annotationIriIsTheNamespaceAndLocalName() {
    assertThat(
        FacetIRIs.iri(ColumnAnnotation.autoIncremented),
        is("https://www.schemacrawler.com/ns/model#autoIncremented"));
    assertThat(
        FacetIRIs.iri(CatalogAnnotation.productName),
        is(FacetIRIs.MODEL_NAMESPACE + "productName"));
    assertThat(
        FacetIRIs.iri(CatalogAnnotation.productVersion),
        is(FacetIRIs.MODEL_NAMESPACE + "productVersion"));
  }

  @Test
  public void conceptIriIsTheNamespaceAndTypeName() {
    assertThat(
        FacetIRIs.iri(ConceptualObjectType.primary_key),
        is("https://www.schemacrawler.com/ns/concept#primary_key"));
    for (final ConceptualObjectType type : ConceptualObjectType.values()) {
      assertThat(
          type.name(), FacetIRIs.iri(type), is(FacetIRIs.CONCEPT_NAMESPACE + type.name()));
    }
  }

  @Test
  public void everyAnnotationIsInTheModelNamespaceAndUnique() {
    final Set<String> iris = new HashSet<>();
    for (final SemanticAnnotation<?> term : allAnnotations()) {
      assertThat(FacetIRIs.iri(term), startsWith(FacetIRIs.MODEL_NAMESPACE));
      assertThat(term.name(), iris.add(FacetIRIs.iri(term)), is(true));
    }
    assertThat(iris.size(), is(29));
  }

  @Test
  public void namespacesAndPrefixes() {
    assertThat(FacetIRIs.MODEL_NAMESPACE, is("https://www.schemacrawler.com/ns/model#"));
    assertThat(FacetIRIs.MODEL_PREFIX, is("sc"));
    assertThat(FacetIRIs.CONCEPT_NAMESPACE, is("https://www.schemacrawler.com/ns/concept#"));
    assertThat(FacetIRIs.CONCEPT_PREFIX, is("scc"));
  }
}
