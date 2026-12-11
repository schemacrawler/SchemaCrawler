/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;

import java.util.Optional;
import org.apache.jena.irix.IRIx;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Schema;
import schemacrawler.utility.identity.KeyId;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;

/**
 * Adapts the identifiers of the Core identity package to Jena IRIs. The IRI is the identifier's own
 * URI, unchanged; this class does no encoding of its own, so it cannot drift from Core.
 */
public class IdentifierAdapter {

  /**
   * Gets the IRI of an identifier, which is its URI.
   *
   * @param id Identifier, never null
   * @return IRI
   */
  public IRIx iri(final ObjectId id) {
    requireNonNull(id, "No identifier provided");
    return IRIx.create(id.toUri().toString());
  }

  /**
   * Gets the IRI of a catalog.
   *
   * @param catalog Catalog
   * @return IRI, or empty if the catalog has no name
   */
  public Optional<IRIx> of(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    return ObjectIds.of(catalog).map(this::iri);
  }

  /**
   * Gets the IRI of a table, view, column, constraint, index or trigger.
   *
   * @param databaseObject Database object
   * @return IRI, or empty if the object has no identifier, such as a key with no name
   */
  public Optional<IRIx> of(final DatabaseObject databaseObject) {
    requireNonNull(databaseObject, "No database object provided");
    return ObjectIds.of(databaseObject).map(this::iri);
  }

  /**
   * Gets the IRI of a schema.
   *
   * @param schema Schema
   * @return IRI, or empty if the schema has no name
   */
  public Optional<IRIx> of(final Schema schema) {
    requireNonNull(schema, "No schema provided");
    return ObjectIds.of(schema).map(this::iri);
  }

  /**
   * Gets the IRI of a column of a primary key, unique constraint, unique index or foreign key.
   *
   * @param key Primary key, unique constraint, unique index or foreign key
   * @param position Position of the column in the key, counting from 1
   * @return IRI, or empty if the key has no identifier
   */
  public Optional<IRIx> ofKeyColumn(final DatabaseObject key, final int position) {
    requireNonNull(key, "No key provided");
    return ObjectIds.of(key)
        .filter(KeyId.class::isInstance)
        .map(KeyId.class::cast)
        .flatMap(keyId -> ObjectIds.keyColumn(keyId, position))
        .map(this::iri);
  }
}
