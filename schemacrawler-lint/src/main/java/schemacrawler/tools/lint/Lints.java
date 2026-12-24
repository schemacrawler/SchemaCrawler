/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.lint;

import static java.util.Objects.requireNonNull;
import static schemacrawler.tools.lint.LintUtility.LINT_COMPARATOR;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Table;
import us.fatehi.utility.Multimap;
import us.fatehi.utility.Options;

/** Immutable collection of lints, with lookup methods useful for reporting. */
// Contrast with the internal lint collector, which is mutable, and shared
// between linters.
public final class Lints implements Options, Iterable<Lint<? extends Serializable>> {

  private final List<Lint<? extends Serializable>> allLints;
  private final Multimap<NamedObjectKey, Lint<?>> lintsByObject;

  public Lints(final Collection<Lint<? extends Serializable>> lints) {

    requireNonNull(lints, "No lints provided");
    allLints = new ArrayList<>(lints);
    allLints.sort(LINT_COMPARATOR);

    lintsByObject = new Multimap<>();
    for (final Lint<?> lint : lints) {
      lintsByObject.add(lint.getObjectKey(), lint);
    }
  }

  /**
   * Get all lints for the catalog, sorted in natural sorting order.
   *
   * @return All lints for a named object.
   */
  public List<Lint<?>> getCatalogLints() {
    final List<Lint<? extends Serializable>> catalogLints =
        allLints.stream()
            .filter(lint -> lint.getObjectType() == ConceptualObjectType.catalog)
            .collect(Collectors.toList());

    final List<Lint<?>> lints = new ArrayList<>(catalogLints);
    lints.sort(LINT_COMPARATOR);
    return List.copyOf(lints);
  }

  /**
   * Get all lints, sorted in natural sorting order.
   *
   * @return All lints in the report.
   */
  public List<Lint<? extends Serializable>> getLints() {
    return new ArrayList<>(allLints);
  }

  /**
   * Get all lints for a given table, sorted in natural sorting order.
   *
   * @return All lints for a named object.
   */
  public List<Lint<?>> getLints(final Table table) {
    requireNonNull(table, "No table provided");
    final List<Lint<? extends Serializable>> lintsForKey = lintsByObject.get(table.key());
    if (lintsForKey == null) {
      return List.of();
    }

    final List<Lint<?>> lints = new ArrayList<>(lintsForKey);
    lints.sort(LINT_COMPARATOR);
    return List.copyOf(lints);
  }

  /**
   * Whether there are any lints in the report.
   *
   * @return True if lint report is empty.
   */
  public boolean isEmpty() {
    return allLints.isEmpty();
  }

  @Override
  public Iterator<Lint<? extends Serializable>> iterator() {
    return getLints().iterator();
  }

  /**
   * Number of lints in the report.
   *
   * @return Number of lints.
   */
  public int size() {
    return allLints.size();
  }

  /**
   * Stream of lints in the report.
   *
   * @return Stream of lints.
   */
  public Stream<Lint<? extends Serializable>> stream() {
    return StreamSupport.stream(spliterator(), false);
  }
}
