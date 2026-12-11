/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;

import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.irix.IRIx;
import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

/** Shared helpers for the builders, which each add the triples for one kind of object. */
abstract class AbstractShapeBuilder {

  protected final Model model;
  protected final IdentifierAdapter identifiers;

  protected AbstractShapeBuilder(final Model model, final IdentifierAdapter identifiers) {
    this.model = requireNonNull(model, "No model provided");
    this.identifiers = requireNonNull(identifiers, "No identifier adapter provided");
  }

  /** Adds the SchemaCrawler identifier of an object, if it has one. */
  protected void addIdentifier(final Resource node, final DatabaseObject object) {
    identifiers
        .of(object)
        .ifPresent(
            iri ->
                node.addProperty(sc(ShaclAnnotations.IDENTIFIER), model.createResource(iri.str())));
  }

  /** Adds a name as {@code sh:name} and {@code rdfs:label}, unless it is blank. */
  protected void addNameAndLabel(final Resource node, final String name) {
    addString(node, SHACLM.name, name);
    addString(node, RDFS.label, name);
  }

  /** Adds the name as {@code sh:name} and {@code rdfs:label}, and the full name. */
  protected void addNames(final Resource node, final DatabaseObject object) {
    addNameAndLabel(node, object.getName());
    addString(node, sc(ShaclAnnotations.FULL_NAME), object.getFullName());
  }

  /** Adds a plain string literal, unless the value is blank. */
  protected void addString(final Resource subject, final Property property, final String value) {
    if (!isBlank(value)) {
      subject.addProperty(property, value);
    }
  }

  /** Gets the node of an object by its SchemaCrawler identifier, or an anonymous node. */
  protected Resource identifiedOrAnonymous(final DatabaseObject object) {
    return identifiers.of(object).map(this::resource).orElseGet(model::createResource);
  }

  /** Creates an xsd:integer literal, which Jena does not create from a Java int. */
  protected Literal integer(final long value) {
    return model.createTypedLiteral(Long.toString(value), XSDDatatype.XSDinteger);
  }

  protected Resource resource(final IRIx iri) {
    return model.createResource(iri.str());
  }

  protected Property sc(final String term) {
    return model.createProperty(term);
  }
}
