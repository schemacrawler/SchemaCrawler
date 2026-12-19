/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;

/** Runs on every Java version, because the vocabulary class must not load Jena. */
public class SemanticAnnotationTest {

  private static List<SemanticAnnotation<?>> all() {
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
  public void blankAndEmptyValuesAreEmpty() {
    final Column column = mock(Column.class);
    when(column.getName()).thenReturn(" ");
    assertThat(ObjectAnnotation.name.extract(column), is(Optional.empty()));
    assertThat(ObjectAnnotation.fullName.extract(column), is(Optional.empty()));
    assertThat(ObjectAnnotation.name.extract(null), is(Optional.empty()));
  }

  @Test
  public void everyTermIsInTheNamespaceAndUnique() {
    final Set<String> terms = new HashSet<>();
    for (final SemanticAnnotation<?> term : all()) {
      assertThat(term.iri(), startsWith(SemanticAnnotation.NAMESPACE));
      assertThat(term.name(), terms.add(term.iri()), is(true));
    }
    assertThat(terms.size(), is(29));
  }

  @Test
  public void extractColumnValues() {
    final Column column = mock(Column.class);
    when(column.isNullable()).thenReturn(true);
    when(column.isAutoIncremented()).thenReturn(false);
    when(column.isSignificant()).thenReturn(true);

    assertThat(ColumnAnnotation.nullable.extract(column), is(Optional.of(true)));
    assertThat(ColumnAnnotation.autoIncremented.extract(column), is(Optional.of(false)));
    assertThat(ColumnAnnotation.isSignificant.extract(column), is(Optional.of(true)));
  }

  @Test
  public void iriIsTheNamespaceAndLocalName() {
    assertThat(
        ColumnAnnotation.autoIncremented.iri(),
        is("https://www.schemacrawler.com/ns/model#autoIncremented"));
    assertThat(
        CatalogAnnotation.productName.iri(), is(SemanticAnnotation.NAMESPACE + "productName"));
    assertThat(
        CatalogAnnotation.productVersion.iri(),
        is(SemanticAnnotation.NAMESPACE + "productVersion"));
  }

  @Test
  public void namespace() {
    assertThat(SemanticAnnotation.NAMESPACE, is("https://www.schemacrawler.com/ns/model#"));
    assertThat(SemanticAnnotation.PREFIX, is("sc"));
  }

  @Test
  public void onlyLiteralTermsHaveExtractors() {
    final long extractable = all().stream().filter(term -> term.extractor() != null).count();
    // The links between nodes need more than the object, so they have no extractor
    assertThat(extractable, is(19L));
  }

  @Test
  public void termWithoutExtractorHasNoValue() {
    assertThat(ObjectAnnotation.parent.extractor(), is(nullValue()));
    assertThat(ObjectAnnotation.parent.extract(mock(Column.class)), is(Optional.empty()));
  }
}
