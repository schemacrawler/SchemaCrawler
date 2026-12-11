/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import java.util.Collection;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.irix.IRIx;
import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Table;
import schemacrawler.schema.Trigger;
import schemacrawler.shacl.annotations.ObjectAnnotation;
import schemacrawler.shacl.annotations.ShaclAnnotation;

/** Shared helpers for the builders, which each add the triples for one kind of object. */
abstract class AbstractShapeBuilder {

  protected final Model model;
  protected final DirectMappingIris iris;
  protected final IdentifierAdapter identifiers;

  protected AbstractShapeBuilder(
      final Model model, final DirectMappingIris iris, final IdentifierAdapter identifiers) {
    this.model = requireNonNull(model, "No model provided");
    this.iris = requireNonNull(iris, "No Direct Mapping IRIs provided");
    this.identifiers = requireNonNull(identifiers, "No identifier adapter provided");
  }

  /**
   * Adds the annotations of a database object, in the order of the terms: the full name of its
   * schema, for a dependent object its parent table and the SchemaCrawler identifier of its parent,
   * then the name, the full name, its SchemaCrawler identifier, and its simple type name. A value
   * that is unknown or blank is left out.
   */
  protected void addAnnotations(final Resource node, final DatabaseObject object) {
    requireNonNull(node, "No node provided");
    requireNonNull(object, "No database object provided");
    addExtracted(node, object, ObjectAnnotation.schema);
    if (object instanceof final DependantObject<?> dependantObject) {
      final DatabaseObject parent = dependantObject.getParent();
      if (parent != null) {
        if (parent instanceof final Table table) {
          node.addProperty(sc(ObjectAnnotation.parent), resource(iris.table(table)));
          if (object instanceof Column || object instanceof Index || object instanceof Trigger) {
            node.addProperty(DCTerms.isPartOf, resource(iris.table(table)));
          }
        }
        identifiers
            .of(parent)
            .ifPresent(
                iri -> node.addProperty(sc(ObjectAnnotation.parentIdentifier), resource(iri)));
      }
    }
    addExtracted(node, object, ObjectAnnotation.name, ObjectAnnotation.fullName);
    if (!isBlank(object.getName())) {
      identifiers.of(object).ifPresent(iri -> addIdentifier(node, iri));
    }
    addExtracted(node, object, ObjectAnnotation.simpleTypeName);
  }

  /**
   * Adds the value of each term that has one for the object. A string is a plain literal, a boolean
   * is an xsd:boolean, a number is an xsd:integer, and a collection adds one literal for each of
   * its members. A term without an extractor is skipped.
   */
  @SafeVarargs
  protected final <T> void addExtracted(
      final Resource node, final T object, final ShaclAnnotation<? super T>... terms) {
    requireNonNull(node, "No node provided");
    requireNonNull(object, "No object provided");
    requireNonNull(terms, "No annotations provided");
    for (final ShaclAnnotation<? super T> term : terms) {
      term.extract(object).ifPresent(value -> addValue(node, sc(term), value));
    }
  }

  /**
   * Adds the SchemaCrawler identifier of a node as {@code sc:identifier}, and, when the node is
   * identified by a Direct Mapping IRI and not by the identifier itself, links the two with {@code
   * skos:exactMatch}.
   */
  protected void addIdentifier(final Resource node, final IRIx identifier) {
    requireNonNull(node, "No node provided");
    requireNonNull(identifier, "No identifier provided");
    final Resource identifierNode = resource(identifier);
    node.addProperty(sc(ObjectAnnotation.identifier), identifierNode);
    if (!identifierNode.equals(node)) {
      node.addProperty(SKOS.exactMatch, identifierNode);
    }
  }

  /** Adds a name as {@code sh:name} and {@code rdfs:label}, unless it is blank. */
  protected void addNameAndLabel(final Resource node, final String name) {
    requireNonNull(node, "No node provided");
    addString(node, SHACLM.name, name);
    addString(node, RDFS.label, name);
  }

  /** Adds a plain string literal, unless the value is blank. */
  protected void addString(final Resource subject, final Property property, final String value) {
    requireNonNull(subject, "No subject provided");
    requireNonNull(property, "No property provided");
    if (!isBlank(value)) {
      subject.addProperty(property, value);
    }
  }

  /** Gets the node of an object by its SchemaCrawler identifier, or an anonymous node. */
  protected Resource identifiedOrAnonymous(final DatabaseObject object) {
    requireNonNull(object, "No database object provided");
    return identifiers.of(object).map(this::resource).orElseGet(model::createResource);
  }

  /** Creates an xsd:integer literal, which Jena does not create from a Java int. */
  protected Literal integer(final long value) {
    return model.createTypedLiteral(Long.toString(value), XSDDatatype.XSDinteger);
  }

  protected Resource resource(final IRIx iri) {
    requireNonNull(iri, "No IRI provided");
    return model.createResource(iri.str());
  }

  protected Property sc(final ShaclAnnotation<?> term) {
    requireNonNull(term, "No annotation provided");
    return model.createProperty(term.iri());
  }

  private void addValue(final Resource node, final Property property, final Object value) {
    if (value instanceof final Collection<?> values) {
      values.forEach(member -> addValue(node, property, member));
    } else if (value instanceof final Boolean flag) {
      node.addLiteral(property, flag.booleanValue());
    } else if (value instanceof final Number number) {
      node.addLiteral(property, integer(number.longValue()));
    } else {
      addString(node, property, value.toString());
    }
  }
}
