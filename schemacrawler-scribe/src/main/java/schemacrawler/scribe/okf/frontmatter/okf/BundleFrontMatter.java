/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter.okf;

import static us.fatehi.utility.Utility.trimToEmpty;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/**
 * OKF bundle-level front matter, which is written only on the root index file. Scribe does not
 * write a license, since it cannot know the license of the documented schema.
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record BundleFrontMatter(String okfVersion, String title, String description) {

  /** The OKF specification version that Scribe writes. */
  public static final String OKF_VERSION = "0.3";

  /** One sentence, language-neutral description of a Scribe bundle, used for routing. */
  public static final String DESCRIPTION =
      "Documentation of the database schema: tables, views, routines and their relationships.";

  public BundleFrontMatter {
    okfVersion = trimToEmpty(okfVersion);
    title = trimToEmpty(title);
    description = trimToEmpty(description);
  }

  public BundleFrontMatter(final String title) {
    this(OKF_VERSION, title, DESCRIPTION);
  }
}
