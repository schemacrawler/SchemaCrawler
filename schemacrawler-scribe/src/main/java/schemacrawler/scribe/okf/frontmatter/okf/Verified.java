/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf.frontmatter.okf;

import static java.util.Objects.requireNonNull;
import static java.util.Objects.requireNonNullElseGet;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

/**
 * A verification event. The trust tier is computed by consumers from the events, so it is not
 * stored.
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record Verified(@JsonIgnore Actor actor, Instant at) {
  public Verified {
    requireNonNull(actor, "No actor provided");
    at = requireNonNullElseGet(at, Instant::now);
  }

  public Verified(final Actor actor) {
    this(actor, null);
  }

  @JsonProperty("by")
  public String by() {
    return actor.toString();
  }
}
