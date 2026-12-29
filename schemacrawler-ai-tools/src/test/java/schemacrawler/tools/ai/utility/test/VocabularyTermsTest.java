/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.utility.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import org.junit.jupiter.api.Test;
import schemacrawler.tools.ai.utility.VocabularyTerms;
import schemacrawler.vocabulary.Vocabulary;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

public class VocabularyTermsTest {

  @Test
  public void absentVocabulary() {
    final ObjectNode node = mapper.createObjectNode();
    assertThat(VocabularyTerms.addTerms(node, null), is(false));
    assertThat(node.size(), is(0));
    assertThat(VocabularyTerms.displayTerms(null), hasSize(0));
  }

  @Test
  public void cappedTerms() {
    final Vocabulary vocabulary = TestVocabularies.trusted(50);
    assertThat(vocabulary.terms().size(), greaterThan(VocabularyTerms.DISPLAY_TERM_LIMIT));
    final ObjectNode node = mapper.createObjectNode();
    assertThat(VocabularyTerms.addTerms(node, vocabulary), is(true));
    final JsonNode terms = node.get("terms");
    assertThat(terms.size(), is(VocabularyTerms.DISPLAY_TERM_LIMIT));
    assertThat(terms.get(0).get("word").asString(), is(vocabulary.terms().get(0).word()));
    assertThat(terms.get(0).get("count").asInt(), is(vocabulary.terms().get(0).objectCount()));
  }

  @Test
  public void trustedTerms() {
    final Vocabulary vocabulary = TestVocabularies.trusted(12);
    final ObjectNode node = mapper.createObjectNode();
    assertThat(VocabularyTerms.addTerms(node, vocabulary), is(true));
    assertThat(node.get("terms").size(), is(vocabulary.terms().size()));
    assertThat(node.get("terms_usage").asString(), is(VocabularyTerms.USAGE_SENTENCE));
  }

  @Test
  public void untrustedVocabulary() {
    final Vocabulary vocabulary = TestVocabularies.untrusted();
    // The vocabulary has terms, but they are not shown because it is not trusted
    assertThat(vocabulary.terms().isEmpty(), is(false));
    final ObjectNode node = mapper.createObjectNode();
    assertThat(VocabularyTerms.addTerms(node, vocabulary), is(false));
    assertThat(VocabularyTerms.displayTerms(vocabulary), hasSize(0));
    assertThat(node.size(), is(0));
    assertThat(node.get("terms"), is(nullValue()));
  }
}
