/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */
package schemacrawler.scribe.okf;

import java.net.URI;
import java.time.Instant;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.TypedObject;
import schemacrawler.scribe.okf.frontmatter.DatabaseObjectDescription;
import schemacrawler.scribe.okf.frontmatter.okf.Actor;
import schemacrawler.scribe.okf.frontmatter.okf.Generated;
import schemacrawler.scribe.okf.frontmatter.okf.SchemaCrawlerActor;
import schemacrawler.scribe.okf.frontmatter.okf.Verified;
import schemacrawler.utility.MetaDataUtility;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;
import us.fatehi.utility.UtilityMarker;

@UtilityMarker
public class FrontMatterUtility {

  public static DatabaseObjectDescription objectDescription(final DatabaseObject databaseObject) {
    if (databaseObject == null) {
      return new DatabaseObjectDescription();
    }
    final String simpleTypeName = MetaDataUtility.getSimpleTypeName(databaseObject).toString();
    final String schemaName = databaseObject.getSchema().getFullName();
    final String name = databaseObject.getName();
    final String fullName = databaseObject.getFullName();

    final String intro;
    final String description;
    if (databaseObject.hasRemarks()) {
      intro = databaseObject.getRemarks();
      description = intro;
    } else {
      intro = "Description of %s %s".formatted(simpleTypeName, fullName);
      description = "Description of " + simpleTypeName;
    }

    final String completeType;
    if (databaseObject instanceof final TypedObject typedObject) {
      completeType = typedObject.getType().toString();
    } else {
      completeType = null;
    }

    final URI resource = ObjectIds.of(databaseObject).map(ObjectId::toUri).orElse(null);

    return new DatabaseObjectDescription(
        simpleTypeName, completeType, schemaName, name, fullName, description, intro, resource);
  }

  /**
   * Creates the verification event for generated content. The event is at the generated timestamp,
   * so that it is current; the current time is used when there is no generated timestamp.
   *
   * @param generated Generated front-matter, may be null
   * @return Verification event
   */
  public static Verified verified(final Generated generated) {
    final Actor scActor = new SchemaCrawlerActor().toActor();
    final Instant at = generated == null ? null : generated.at();
    return new Verified(scActor, at);
  }

  private FrontMatterUtility() {
    // Prevent instantiation
  }
}
