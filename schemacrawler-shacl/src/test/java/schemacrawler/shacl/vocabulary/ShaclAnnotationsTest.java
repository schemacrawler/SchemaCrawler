/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Runs on every Java version, because the vocabulary class must not load Jena. */
public class ShaclAnnotationsTest {

  @Test
  public void everyTermIsInTheNamespaceAndUnique() throws IllegalAccessException {
    final Set<String> terms = new HashSet<>();
    for (final Field field : ShaclAnnotations.class.getFields()) {
      if (!Modifier.isStatic(field.getModifiers())
          || "NAMESPACE".equals(field.getName())
          || "PREFIX".equals(field.getName())) {
        continue;
      }
      final String term = (String) field.get(null);
      assertThat(term, startsWith(ShaclAnnotations.NAMESPACE));
      assertThat(field.getName(), terms.add(term), is(true));
    }
    assertThat(terms.size(), is(29));
  }

  @Test
  public void namespace() {
    assertThat(ShaclAnnotations.NAMESPACE, is("https://www.schemacrawler.com/ns/shacl#"));
    assertThat(ShaclAnnotations.PREFIX, is("sc"));
  }
}
