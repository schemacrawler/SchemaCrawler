/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.NamedObjectKey;
import us.fatehi.utility.database.IgnoreSystemGeneratedNames;
import us.fatehi.utility.string.StringFormat;

/**
 * The tokenized names of the objects in a catalog, indexed once by the kind of object, so that each
 * step of the analysis can look up what it needs.
 */
final class Names {

  /** Collects names. */
  static final class Builder {

    private final List<NamedItem> items = new ArrayList<>();
    private final Predicate<String> systemGeneratedNames = new IgnoreSystemGeneratedNames();

    void add(final ObjectKind kind, final DependantObject<?> object) {
      requireNonNull(kind, "No object kind provided");
      requireNonNull(object, "No object provided");
      add(kind, object.key(), object.getParent().key(), object.getName());
    }

    void add(final ObjectKind kind, final NamedObject object) {
      requireNonNull(kind, "No object kind provided");
      requireNonNull(object, "No object provided");
      add(kind, object.key(), null, object.getName());
    }

    Names build() {
      return new Names(items);
    }

    /**
     * Adds a name.
     *
     * @param kind The kind of object
     * @param key The key that identifies the object
     * @param parentKey The key of the table or routine that contains the object, or null for a
     *     top-level object
     * @param name The name of the object, which may be blank. A system-generated name is left out.
     */
    private void add(
        final ObjectKind kind,
        final NamedObjectKey key,
        final NamedObjectKey parentKey,
        final String name) {
      requireNonNull(kind, "No object kind provided");
      requireNonNull(key, new StringFormat("No key for %s <%s>", kind, name));
      if (isBlank(name)) {
        LOGGER.log(Level.WARNING, new StringFormat("No name for %s <%s>", kind, key));
        return;
      }
      if (systemGeneratedNames.test(name)) {
        // The database made up the name, so it says nothing about the schema
        return;
      }
      final Tokenization tokenization = NameTokenizer.tokenize(name);
      items.add(new NamedItem(kind, key, parentKey, tokenization));
    }
  }

  private static final Logger LOGGER = Logger.getLogger(Names.class.getName());

  static Builder builder() {
    return new Builder();
  }

  private static Map<ObjectKind, List<NamedItem>> groupByKind(final List<NamedItem> items) {
    final Map<ObjectKind, List<NamedItem>> byKind = new EnumMap<>(ObjectKind.class);
    for (final NamedItem item : items) {
      byKind.computeIfAbsent(item.kind(), key -> new ArrayList<>()).add(item);
    }
    byKind.replaceAll((kind, kindItems) -> List.copyOf(kindItems));
    return Collections.unmodifiableMap(byKind);
  }

  private final List<NamedItem> items;

  private final Map<ObjectKind, List<NamedItem>> itemsByKind;

  private Names(final List<NamedItem> items) {
    requireNonNull(items, "No items provided");
    this.items = List.copyOf(items);
    itemsByKind = groupByKind(this.items);
  }

  @Override
  public String toString() {
    return String.format("names (%d items)", items.size());
  }

  /** Every stem used in any name, in alphabetical order. The set cannot be modified. */
  Set<String> allStems() {
    final Set<String> stems = new TreeSet<>();
    for (final NamedItem item : items) {
      stems.addAll(item.stems());
    }
    return Collections.unmodifiableSet(stems);
  }

  List<NamedItem> items() {
    return items;
  }

  List<NamedItem> itemsOfKind(final ObjectKind kind) {
    return itemsByKind.getOrDefault(kind, List.of());
  }

  int tableCount() {
    return itemsOfKind(ObjectKind.TABLE).size();
  }
}
