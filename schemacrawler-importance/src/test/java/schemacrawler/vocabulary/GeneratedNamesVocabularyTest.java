/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;

import java.util.List;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;

/** Tests that generated names and ignored words do not become terms of the vocabulary. */
public class GeneratedNamesVocabularyTest {

  /** Lets a small catalog be trusted, so that its terms can be seen. */
  private static final VocabularyThresholds LENIENT =
      new VocabularyThresholds(3, 0.3, 10, 0.25, 1, 0);

  private static List<String> stems(final Catalog catalog) {
    final Vocabulary vocabulary =
        VocabularyBuilder.builder(catalog).withThresholds(LENIENT).build();
    return vocabulary.terms().stream().map(VocabularyTerm::stem).toList();
  }

  @Test
  public void generatedNotNullConstraintNamesAreIgnored() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_id")
            .constraints("2200_16386_1_not_null", "2200_16386_2_not_null")
            .table("customer_address", "address_id")
            .constraints("2200_16390_1_not_null", "2200_16390_2_not_null")
            .table("customer_contact", "contact_id")
            .constraints("2200_16394_1_not_null", "2200_16394_2_not_null")
            .build();

    final List<String> stems = stems(catalog);

    assertThat(stems, hasItem("customer"));
    assertThat(stems, not(hasItem("null")));
  }

  @Test
  public void tableAndColumnNotNullConstraintNamesAreIgnored() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_id")
            .constraints("customer_account_account_id_not_null")
            .table("customer_address", "address_id")
            .constraints("customer_address_address_id_not_null")
            .table("customer_contact", "contact_id")
            .constraints("customer_contact_contact_id_not_null")
            .build();

    assertThat(stems(catalog), not(hasItem("null")));
  }

  @Test
  public void ignoredWordInUserChosenNameIsDropped() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("alpha_null_reason", "alpha_id")
            .table("bravo_null_reason", "bravo_id")
            .table("charlie_null_reason", "charlie_id")
            .build();

    final List<String> stems = stems(catalog);

    assertThat(stems, hasItem("reason"));
    assertThat(stems, not(hasItem("null")));
  }

  @Test
  public void systemColumnWordInConstraintNamesIsDropped() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_id", "rowguid")
            .constraints("ak_customer_account_rowguid")
            .table("customer_address", "address_id", "rowguid")
            .constraints("ak_customer_address_rowguid")
            .table("customer_contact", "contact_id", "rowguid")
            .constraints("ak_customer_contact_rowguid")
            .build();

    final List<String> stems = stems(catalog);

    assertThat(stems, hasItem("customer"));
    assertThat(stems, not(hasItem("rowguid")));
  }

  @Test
  public void engineAddedWordInAUserColumnIsDropped() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_id", "customer_rowid")
            .table("customer_address", "address_id", "address_rowid")
            .table("customer_contact", "contact_id", "contact_rowid")
            .build();

    final List<String> stems = stems(catalog);

    assertThat(stems, hasItem("customer"));
    assertThat(stems, not(hasItem("rowid")));
  }

  @Test
  public void classWordsAreDropped() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_number", "created_dttm")
            .table("customer_address", "address_number", "created_dttm")
            .table("customer_contact", "contact_number", "created_dttm")
            .build();

    final List<String> stems = stems(catalog);

    assertThat(stems, hasItem("customer"));
    assertThat(stems, not(hasItem("number")));
    assertThat(stems, not(hasItem("dttm")));
  }

  @Test
  public void classWordsAreDroppedInAnyLetterCase() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "ACCOUNT_NUMBER")
            .table("customer_address", "Address_Number")
            .table("customer_contact", "contactNumber")
            .build();

    assertThat(stems(catalog), not(hasItem("number")));
  }

  @Test
  public void userChosenConstraintNamesStillContribute() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("customer_account", "account_id")
            .constraints("fk_order_customer")
            .table("customer_address", "address_id")
            .constraints("fk_order_customer")
            .table("customer_contact", "contact_id")
            .constraints("fk_order_customer")
            .build();

    assertThat(stems(catalog), hasItems("order", "customer"));
  }

  @Test
  public void nonIgnoredWordsAreKept() {
    final Catalog catalog =
        new TestCatalogBuilder()
            .table("alpha_customer", "alpha_id")
            .table("bravo_customer", "bravo_id")
            .table("charlie_customer", "charlie_id")
            .table("delta_order", "delta_id")
            .table("echo_order", "echo_id")
            .table("foxtrot_order", "foxtrot_id")
            .build();

    assertThat(stems(catalog), hasItems("customer", "order"));
  }
}
