/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.jena.graph.GraphMemFactory;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.Triple;
import org.apache.jena.sparql.graph.GraphWrapper;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.apache.jena.util.iterator.WrappedIterator;

/**
 * An in-memory graph that lists its triples in the order they were added. Jena's own in-memory
 * graphs list triples in hash order, so the writers that follow the graph order (Turtle blocks,
 * N-Triples, JSON-LD and others) would otherwise write the shapes in an arbitrary order. Lookups
 * with a pattern are delegated to the wrapped graph, and only a request for all triples, or for all
 * the triples of one subject, is answered in insertion order. The Turtle writer asks for the
 * triples of one subject, so a subject's predicates are written in the order they were added.
 */
final class InsertionOrderedGraph extends GraphWrapper {

  // Subjects in the order they first appeared, each with its triples in the order
  // they were added
  private final Map<Node, Set<Triple>> insertionOrder = new LinkedHashMap<>();

  InsertionOrderedGraph() {
    super(GraphMemFactory.createDefaultGraph());
  }

  @Override
  public void add(final Triple triple) {
    requireNonNull(triple, "No triple provided");
    super.add(triple);
    insertionOrder
        .computeIfAbsent(triple.getSubject(), subject -> new LinkedHashSet<>())
        .add(triple);
  }

  @Override
  public void clear() {
    super.clear();
    insertionOrder.clear();
  }

  @Override
  public void delete(final Triple triple) {
    requireNonNull(triple, "No triple provided");
    super.delete(triple);
    final Set<Triple> triples = insertionOrder.get(triple.getSubject());
    if (triples != null) {
      triples.remove(triple);
      if (triples.isEmpty()) {
        insertionOrder.remove(triple.getSubject());
      }
    }
  }

  @Override
  public ExtendedIterator<Triple> find() {
    final List<Triple> triples = new ArrayList<>();
    insertionOrder.values().forEach(triples::addAll);
    return WrappedIterator.create(triples.iterator());
  }

  @Override
  public ExtendedIterator<Triple> find(final Node s, final Node p, final Node o) {
    // Jena also uses null as a wildcard in a pattern
    return find(
        Triple.createMatch(
            s == null ? Node.ANY : s, p == null ? Node.ANY : p, o == null ? Node.ANY : o));
  }

  @Override
  public ExtendedIterator<Triple> find(final Triple triple) {
    requireNonNull(triple, "No triple provided");
    if (Triple.ANY.equals(triple)) {
      return find();
    }
    if (triple.getSubject().isConcrete()
        && !triple.getPredicate().isConcrete()
        && !triple.getObject().isConcrete()) {
      final Set<Triple> triples = insertionOrder.get(triple.getSubject());
      return WrappedIterator.create(
          triples == null
              ? new ArrayList<Triple>().iterator()
              : new ArrayList<>(triples).iterator());
    }
    return super.find(triple);
  }
}
