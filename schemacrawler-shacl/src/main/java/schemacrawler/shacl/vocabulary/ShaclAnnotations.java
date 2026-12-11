/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.vocabulary;

import us.fatehi.utility.UtilityMarker;

/**
 * Terms of the SchemaCrawler SHACL vocabulary, as IRI strings. This class holds only strings, so
 * that loading it never loads Jena.
 */
@UtilityMarker
public final class ShaclAnnotations {

  /** Namespace of the SchemaCrawler SHACL vocabulary, with the prefix {@code sc}. */
  public static final String NAMESPACE = "https://www.schemacrawler.com/ns/shacl#";

  /** Preferred prefix of the namespace. */
  public static final String PREFIX = "sc";

  // Annotations of every database object, listed in the order the builders add
  // them. The parent
  // terms are only for dependent objects: those that belong to a table.
  public static final String SCHEMA = NAMESPACE + "schema";
  public static final String PARENT = NAMESPACE + "parent";
  public static final String PARENT_IDENTIFIER = NAMESPACE + "parentIdentifier";
  public static final String NAME = NAMESPACE + "name";
  public static final String FULL_NAME = NAMESPACE + "fullName";
  public static final String IDENTIFIER = NAMESPACE + "identifier";
  public static final String SIMPLE_TYPE_NAME = NAMESPACE + "simpleTypeName";
  public static final String DATA_TYPE = NAMESPACE + "dataType";

  // Header
  public static final String PRODUCT_NAME = NAMESPACE + "productName";
  public static final String PRODUCT_VERSION = NAMESPACE + "productVersion";

  // Keys and foreign keys
  public static final String KEY_COLUMN = NAMESPACE + "keyColumn";
  public static final String ORDINAL = NAMESPACE + "ordinal";
  public static final String COLUMN = NAMESPACE + "column";
  public static final String REFERENCES = NAMESPACE + "references";

  // Columns
  public static final String NULLABLE = NAMESPACE + "nullable";
  public static final String AUTO_INCREMENTED = NAMESPACE + "autoIncremented";
  public static final String IS_SIGNIFICANT = NAMESPACE + "isSignificant";
  public static final String PRECISION = NAMESPACE + "precision";
  public static final String SCALE = NAMESPACE + "scale";

  // Indexes
  public static final String INDEX_TYPE = NAMESPACE + "indexType";

  // Tables
  public static final String TABLE_TYPE = NAMESPACE + "tableType";

  // CHECK constraints and triggers
  public static final String CHECK_CONSTRAINT = NAMESPACE + "checkConstraint";
  public static final String CHECK_DEFINITION = NAMESPACE + "checkDefinition";
  public static final String TRIGGER = NAMESPACE + "trigger";
  public static final String TRIGGER_EVENT = NAMESPACE + "triggerEvent";
  public static final String TRIGGER_TIMING = NAMESPACE + "triggerTiming";

  // Foreign key rules
  public static final String UPDATE_RULE = NAMESPACE + "updateRule";
  public static final String DELETE_RULE = NAMESPACE + "deleteRule";
  public static final String DEFERRABILITY = NAMESPACE + "deferrability";

  private ShaclAnnotations() {
    // Prevent instantiation
  }
}
