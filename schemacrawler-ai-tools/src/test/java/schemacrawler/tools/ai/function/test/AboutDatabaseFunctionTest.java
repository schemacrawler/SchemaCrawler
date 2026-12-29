/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.function.test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static schemacrawler.tools.ai.utility.JsonUtility.mapper;

import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.schema.Catalog;
import schemacrawler.test.utility.crawl.LightCatalogUtility;
import schemacrawler.tools.ai.functions.AboutDatabaseFunctionDefinition;
import schemacrawler.tools.ai.tools.FunctionCallback;
import schemacrawler.tools.ai.utility.VocabularyTerms;
import schemacrawler.tools.ai.utility.test.TestVocabularies;
import schemacrawler.vocabulary.Vocabulary;
import tools.jackson.databind.JsonNode;
import us.fatehi.test.utility.TestObjectUtility;

public class AboutDatabaseFunctionTest {

  private final Catalog catalog = LightCatalogUtility.lightCatalog();

  @Test
  public void reportsDatabaseProductAndServerInformation() throws Exception {
    final JsonNode result = aboutDatabase(ImportanceModelBuilder.builder(catalog).build());

    final JsonNode databaseServer = result.get("database_server");
    assertThat(databaseServer.has("alias"), is(false));
    assertThat(databaseServer.get("database_product").get("name").asString(), is("Test Database"));
    assertThat(result.get("server_info").isArray(), is(true));
  }

  @Test
  public void termsAreReportedOnlyWhenTheVocabularyIsTrusted() throws Exception {
    final JsonNode untrusted = aboutDatabase(model(TestVocabularies.untrusted()));
    assertThat(untrusted.has("terms"), is(false));
    assertThat(untrusted.has("terms_usage"), is(false));

    final Vocabulary vocabulary = TestVocabularies.trusted(12);
    final JsonNode trusted = aboutDatabase(model(vocabulary));
    assertThat(trusted.get("terms").size(), is(vocabulary.terms().size()));
    assertThat(trusted.get("terms_usage").asString(), is(VocabularyTerms.USAGE_SENTENCE));
  }

  @Test
  public void descriptionSaysToStartThere() {
    final String description = new AboutDatabaseFunctionDefinition().getDescription();

    assertThat(description, containsString("Start here"));
    assertThat(description, containsString("most used terms in object names"));
  }

  private JsonNode aboutDatabase(final ImportanceModel importanceModel) throws Exception {
    final FunctionCallback<?> callback =
        new FunctionCallback<>(
            new AboutDatabaseFunctionDefinition(),
            catalog,
            TestObjectUtility.makeTestObject(ERModel.class),
            importanceModel);
    return mapper.readTree(callback.execute(null, null).get());
  }

  private ImportanceModel model(final Vocabulary vocabulary) {
    return ImportanceModelBuilder.builder(catalog).withVocabulary(vocabulary).build();
  }
}
