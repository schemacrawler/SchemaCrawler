/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.utility;

import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.serialization.DeserializationPolicy;
import schemacrawler.serialization.ModelSerializer;

/** Reads and writes an importance model. */
public final class ImportanceModelSerializer extends ModelSerializer<ImportanceModel> {

  private static final DeserializationPolicy POLICY =
      DeserializationPolicy.allowing(
          "org\\.jgrapht\\..*",
          "us\\.fatehi\\.utility\\.[A-Z].*",
          "us\\.fatehi\\.utility\\.property\\.[A-Z].*",
          "schemacrawler\\.(schema(crawler)?|crawl)\\.[A-Z].*",
          "schemacrawler\\.namedobject\\.[A-Z].*",
          "schemacrawler\\.importance\\.model\\.[A-Z].*",
          "schemacrawler\\.importance\\.model\\.implementation\\.[A-Z].*",
          "schemacrawler\\.tools\\.utility\\.[A-Z].*",
          "schemacrawler\\.utility\\.[A-Z].*",
          "schemacrawler\\.vocabulary\\.[A-Z].*",
          "schemacrawler\\.[A-Z].*");

  public ImportanceModelSerializer() {
    super(ImportanceModel.class, POLICY);
  }
}
