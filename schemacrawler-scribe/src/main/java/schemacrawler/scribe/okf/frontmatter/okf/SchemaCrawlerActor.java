/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter.okf;

import java.util.Locale;
import schemacrawler.schemacrawler.Version;
import us.fatehi.utility.property.ProductVersion;

public final class SchemaCrawlerActor {

  private final String producer;
  private final String version;

  public SchemaCrawlerActor() {
    final ProductVersion productVersion = Version.version();
    producer =
        productVersion.getProductName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    version = productVersion.getProductVersion();
  }

  public Actor toActor() {
    return new Actor(producer, version);
  }
}
