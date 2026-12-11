/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;

/**
 * An annotation of the SchemaCrawler SHACL vocabulary, for a kind of database object. The
 * annotations are enums whose constants are named like the local names of the terms. An annotation
 * may carry an extractor, which reads its value from a database object, so a generator can write
 * the annotations of an object by walking them. An annotation whose value needs more than the
 * object, such as a link to another node, has no extractor. The annotations hold no Jena types, so
 * loading them never loads Jena.
 *
 * @param <T> Type of the database object that the annotation describes
 */
public interface ShaclAnnotation<T> {

  /** Namespace of the SchemaCrawler SHACL vocabulary, with the prefix {@code sc}. */
  String NAMESPACE = "https://www.schemacrawler.com/ns/shacl#";

  /** Preferred prefix of the namespace. */
  String PREFIX = "sc";

  /**
   * The text of an enum value that SchemaCrawler reports, or null when the value is missing or is
   * the constant {@code unknown}, which means SchemaCrawler could not tell.
   */
  static String knownValue(final Object value) {
    if (value == null || "unknown".equalsIgnoreCase(value.toString())) {
      return null;
    }
    return value.toString();
  }

  /** Local name of the term, which is the name of the enum constant. */
  String name();

  /** Function that reads the value of the term from an object, or null if the term has none. */
  Function<T, Object> extractor();

  /** Full IRI of the term. */
  default String iri() {
    return NAMESPACE + name();
  }

  /**
   * Reads the value of the term from an object. The value is a {@link String}, {@link Boolean},
   * {@link Number}, or a {@link Collection} of those. It is empty if the term has no extractor, or
   * if the object has no value for it: a null, a blank string or an empty collection.
   */
  default Optional<Object> extract(final T object) {
    final Function<T, Object> extractor = extractor();
    if (extractor == null || object == null) {
      return Optional.empty();
    }
    final Object value = extractor.apply(object);
    if (value == null
        || (value instanceof final String text && text.isBlank())
        || (value instanceof final Collection<?> collection && collection.isEmpty())) {
      return Optional.empty();
    }
    return Optional.of(value);
  }
}
