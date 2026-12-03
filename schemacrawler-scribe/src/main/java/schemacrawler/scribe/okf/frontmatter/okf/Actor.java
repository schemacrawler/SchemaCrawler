/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter.okf;

import static us.fatehi.utility.Utility.requireNotBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

/**
 * An OKF tool actor, identified as {@code <producer>/<version>}. The producer cannot contain
 * whitespace, slashes or colons, and the version cannot contain whitespace.
 */
public record Actor(String producer, String version) {

  public Actor {
    producer = requireNotBlank(trimToEmpty(producer), "No actor producer provided");
    version = requireNotBlank(trimToEmpty(version), "No actor version provided");
    if (producer.matches(".*[\\s/:].*")) {
      throw new IllegalArgumentException("Invalid actor producer: " + producer);
    }
    if (version.matches(".*\\s.*")) {
      throw new IllegalArgumentException("Invalid actor version: " + version);
    }
  }

  @Override
  public String toString() {
    return "%s/%s".formatted(producer, version);
  }
}
