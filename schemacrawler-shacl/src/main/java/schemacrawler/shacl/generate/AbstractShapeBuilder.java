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
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDFS;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.Trigger;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;
import schemacrawler.utility.MetaDataUtility;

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
   * Adds the annotations of a database object, in the order of their names: the full name of its
   * schema, for a dependent object its parent table (the Direct Mapping IRI) and the SchemaCrawler
   * identifier of its parent, then the name, the full name, its SchemaCrawler identifier, and its
   * simple type name. The name, full name and identifier are left out for an object that has no
   * name, and the simple type name is left out when it is unknown.
   */
  protected void addAnnotations(final Resource node, final DatabaseObject object) {
    final Schema schema = object.getSchema();
    if (schema != null) {
      addString(node, sc(ShaclAnnotations.SCHEMA), schema.getFullName());
    }
    if (object instanceof final DependantObject<?> dependantObject) {
      final DatabaseObject parent = dependantObject.getParent();
      if (parent != null) {
        if (parent instanceof final Table table) {
          node.addProperty(sc(ShaclAnnotations.PARENT), resource(iris.table(table)));
          if (object instanceof Column || object instanceof Index || object instanceof Trigger) {
            node.addProperty(DCTerms.isPartOf, resource(iris.table(table)));
          }
        }
        identifiers
            .of(parent)
            .ifPresent(
                iri -> node.addProperty(sc(ShaclAnnotations.PARENT_IDENTIFIER), resource(iri)));
      }
    }
    if (!isBlank(object.getName())) {
      addString(node, sc(ShaclAnnotations.NAME), object.getName());
      addString(node, sc(ShaclAnnotations.FULL_NAME), object.getFullName());
      identifiers
          .of(object)
          .ifPresent(iri -> node.addProperty(sc(ShaclAnnotations.IDENTIFIER), resource(iri)));
    }
    final String typeName;
    if (object instanceof final DependantObject<?> dependantObject) {
      typeName = MetaDataUtility.getSimpleDependantObjectType(dependantObject).name();
    } else {
      typeName = MetaDataUtility.getSimpleTypeName(object).name();
    }
    if (!"unknown".equals(typeName)) {
      node.addProperty(sc(ShaclAnnotations.SIMPLE_TYPE_NAME), typeName);
    }
  }

  /** Adds a name as {@code sh:name} and {@code rdfs:label}, unless it is blank. */
  protected void addNameAndLabel(final Resource node, final String name) {
    addString(node, SHACLM.name, name);
    addString(node, RDFS.label, name);
  }

  /** Adds a plain string literal, unless the value is blank. */
  protected void addString(final Resource subject, final Property property, final String value) {
    if (!isBlank(value)) {
      subject.addProperty(property, value);
    }
  }

  /**
   * Adds the simple type name of an object, such as {@code table} or {@code column}, and the full
   * name of its schema, unless they are unknown or blank.
   */
  protected void addTypeAndSchema(final Resource node, final DatabaseObject object) {
    final String typeName;
    if (object instanceof final DependantObject<?> dependantObject) {
      typeName = MetaDataUtility.getSimpleDependantObjectType(dependantObject).name();
    } else {
      typeName = MetaDataUtility.getSimpleTypeName(object).name();
    }
    if (!"unknown".equals(typeName)) {
      node.addProperty(sc(ShaclAnnotations.SIMPLE_TYPE_NAME), typeName);
    }
    final Schema schema = object.getSchema();
    if (schema != null) {
      addString(node, sc(ShaclAnnotations.SCHEMA), schema.getFullName());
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
