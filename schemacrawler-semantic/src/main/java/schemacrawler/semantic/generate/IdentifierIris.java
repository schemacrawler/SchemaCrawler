/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.Optional;
import org.apache.jena.irix.IRIx;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Schema;
import schemacrawler.utility.identity.KeyId;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;

/**
 * Gives the identifiers of the Core identity package as Jena IRIs. The IRI is the identifier's own
 * URI, unchanged; this class does no encoding of its own, so it cannot drift from Core.
 */
final class IdentifierIris {

  private final String databaseScope;

  /** Creates IRIs that give identifiers the placeholder scope. */
  IdentifierIris() {
    this(ObjectId.SCOPE);
  }

  /**
   * Creates the identifier IRIs.
   *
   * @param databaseScope Database scope of the identifiers
   * @throws IllegalArgumentException If the scope is not valid
   */
  IdentifierIris(final String databaseScope) {
    this.databaseScope = ObjectId.requireScope(databaseScope);
  }

  /**
   * Gets the IRI of a table, view, column, constraint, index or trigger.
   *
   * @param databaseObject Database object
   * @return IRI, or empty if the object has no stable identifier, such as a key with no name or a
   *     system-generated name
   */
  Optional<IRIx> ofDatabaseObject(final DatabaseObject databaseObject) {
    requireNonNull(databaseObject, "No database object provided");
    return ObjectIds.of(databaseObject).map(this::iri);
  }

  /**
   * Gets the IRI of a column of a primary key, unique constraint, unique index or foreign key.
   *
   * @param key Primary key, unique constraint, unique index or foreign key
   * @param columnName Name of the column, which is that of the referencing column for a foreign key
   * @return IRI, or empty if the key has no identifier or the column has no name
   */
  Optional<IRIx> ofKeyColumn(final DatabaseObject key, final String columnName) {
    requireNonNull(key, "No key provided");
    return ObjectIds.of(key)
        .filter(KeyId.class::isInstance)
        .map(KeyId.class::cast)
        .flatMap(keyId -> ObjectIds.keyColumn(keyId, columnName))
        .map(this::iri);
  }

  /**
   * Gets the IRI of a schema.
   *
   * @param schema Schema
   * @return IRI, or empty if the schema has no name
   */
  Optional<IRIx> ofSchema(final Schema schema) {
    requireNonNull(schema, "No schema provided");
    return ObjectIds.of(schema).map(this::iri);
  }

  /**
   * Gets the IRI of an identifier, which is its URI.
   *
   * @param id Identifier, never null
   * @return IRI
   */
  private IRIx iri(final ObjectId id) {
    requireNonNull(id, "No identifier provided");
    return IRIx.create(id.toUri(databaseScope).toString());
  }
}
