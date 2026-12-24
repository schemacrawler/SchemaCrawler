/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.scribe.model;

import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.DatabaseObject;

/**
 * One object-to-object "used by" cross-reference row for template rendering. A type is null when
 * the object is of no known kind.
 */
public record CrossReferenceEntry(
    DatabaseObject databaseObject,
    ConceptualObjectType databaseObjectType,
    DatabaseObject usedByDatabaseObject,
    ConceptualObjectType usedByDatabaseObjectType) {}
