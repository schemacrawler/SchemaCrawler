/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;

import schemacrawler.schema.Catalog;
import us.fatehi.utility.Builder;

/** Builds an immutable vocabulary from a SchemaCrawler catalog. */
public final class VocabularyBuilder implements Builder<Vocabulary> {

  /**
   * Creates a vocabulary builder for a catalog.
   *
   * @param catalog Catalog to read the object names from
   * @return Vocabulary builder
   */
  public static VocabularyBuilder builder(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    return new VocabularyBuilder(catalog);
  }

  private final Catalog catalog;

  private VocabularyThresholds thresholds;

  private VocabularyBuilder(final Catalog catalog) {
    this.catalog = requireNonNull(catalog, "No catalog provided");
    thresholds = VocabularyThresholds.DEFAULT;
  }

  /** {@inheritDoc} */
  @Override
  public Vocabulary build() {
    return CatalogVocabularyAnalyzer.analyze(catalog, thresholds);
  }

  /**
   * Sets the thresholds used to build the vocabulary.
   *
   * @param thresholds Thresholds to apply
   * @return This builder
   */
  public VocabularyBuilder withThresholds(final VocabularyThresholds thresholds) {
    if (thresholds == null) {
      this.thresholds = VocabularyThresholds.DEFAULT;
    } else {
      this.thresholds = thresholds;
    }
    return this;
  }
}
