/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.SKOS;
import org.apache.jena.vocabulary.XSD;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.annotations.ConceptualObjectType;
import schemacrawler.semantic.annotations.SemanticAnnotation;

/**
 * Generates a SHACL shapes graph from a catalog. It uses only the catalog, so it works on a
 * filtered catalog and on an offline snapshot, and it needs no database connection. A schema that
 * has no table in the catalog is left out.
 */
public class ShaclGenerator {

  private final DirectMappingIris iris;
  private final IdentifierAdapter identifiers;
  private final String title;

  /**
   * Creates a generator.
   *
   * @param baseIri Base IRI of the Direct Mapping IRIs; a trailing slash is added when missing
   * @param title Output title, used as the label of the header; may be blank
   */
  public ShaclGenerator(final String baseIri, final String title) {
    iris = new DirectMappingIris(requireNonNull(baseIri, "No base IRI provided"));
    identifiers = new IdentifierAdapter();
    this.title = trimToEmpty(title);
  }

  /**
   * Generates the shapes graph.
   *
   * @param catalog Catalog, never null
   * @return Model with the standard prefixes
   */
  public Model generate(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    // Nodes are written in the order they are created: header, then each schema
    // with its tables
    final Model model = ModelFactory.createModelForGraph(new InsertionOrderedGraph());
    declarePrefixes(model);

    final List<Schema> schemas = new ArrayList<>();
    final Map<Schema, Collection<Table>> tablesBySchema = new LinkedHashMap<>();
    for (final Schema schema : catalog.getSchemas()) {
      final Collection<Table> tables = catalog.getTables(schema);
      if (!tables.isEmpty()) {
        schemas.add(schema);
        tablesBySchema.put(schema, tables);
      }
    }

    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    final UniquenessBuilder uniquenessBuilder =
        new UniquenessBuilder(model, iris, identifiers, keyColumns);
    final TableBuilder tableBuilder =
        new TableBuilder(
            model,
            iris,
            identifiers,
            new ColumnBuilder(model, iris, identifiers),
            new ForeignKeyBuilder(model, iris, identifiers, keyColumns),
            uniquenessBuilder,
            new ConstraintBuilder(model, iris, identifiers));
    final SchemaBuilder schemaBuilder = new SchemaBuilder(model, iris, identifiers);

    new HeaderBuilder(model, iris, identifiers).build(catalog, schemas, title);
    // The concept scheme is the same for every catalog, and comes right after the
    // header, so that the definitions come before the nodes that point to them
    new ConceptSchemeBuilder().build(model);
    for (final Map.Entry<Schema, Collection<Table>> entry : tablesBySchema.entrySet()) {
      schemaBuilder.build(entry.getKey(), entry.getValue());
      for (final Table table : entry.getValue()) {
        tableBuilder.build(table);
      }
    }
    // The inverse shapes go on the shapes of the referenced tables, so they come
    // after all tables
    final List<Table> allTables =
        tablesBySchema.values().stream().flatMap(Collection::stream).toList();
    new InverseLinkBuilder(model, iris, identifiers, uniquenessBuilder).build(allTables);
    return model;
  }

  private void declarePrefixes(final Model model) {
    model.setNsPrefix("sh", SHACLM.NS);
    model.setNsPrefix("xsd", XSD.NS);
    model.setNsPrefix("rdfs", RDFS.getURI());
    model.setNsPrefix("dcterms", DCTerms.NS);
    model.setNsPrefix("dcat", DCAT.NS);
    model.setNsPrefix("owl", OWL2.NS);
    model.setNsPrefix("skos", SKOS.getURI());
    model.setNsPrefix(SemanticAnnotation.PREFIX, SemanticAnnotation.NAMESPACE);
    model.setNsPrefix(ConceptualObjectType.PREFIX, ConceptualObjectType.NAMESPACE);
  }
}
