/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCAT;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.OWL2;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.XSD;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;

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
    this.title = title == null ? "" : title;
  }

  /**
   * Generates the shapes graph.
   *
   * @param catalog Catalog, never null
   * @return Model with the standard prefixes
   */
  public Model generate(final Catalog catalog) {
    requireNonNull(catalog, "No catalog provided");
    final Model model = ModelFactory.createDefaultModel();
    declarePrefixes(model);

    final KeyColumnBuilder keyColumns = new KeyColumnBuilder(model, iris, identifiers);
    final TableBuilder tableBuilder =
        new TableBuilder(
            model,
            iris,
            identifiers,
            new ColumnBuilder(model, iris, identifiers),
            new ForeignKeyBuilder(model, iris, identifiers, keyColumns),
            new UniquenessBuilder(model, iris, identifiers, keyColumns),
            new ConstraintBuilder(model, identifiers));
    final SchemaBuilder schemaBuilder = new SchemaBuilder(model, iris, identifiers);

    final List<Schema> schemas = new ArrayList<>();
    for (final Schema schema : catalog.getSchemas()) {
      final Collection<Table> tables = catalog.getTables(schema);
      if (tables.isEmpty()) {
        continue;
      }
      schemas.add(schema);
      schemaBuilder.build(schema, tables);
      for (final Table table : tables) {
        tableBuilder.build(table);
      }
    }
    new HeaderBuilder(model, iris, identifiers).build(catalog, schemas, title);
    return model;
  }

  private void declarePrefixes(final Model model) {
    model.setNsPrefix("sh", SHACLM.NS);
    model.setNsPrefix("xsd", XSD.NS);
    model.setNsPrefix("rdfs", RDFS.getURI());
    model.setNsPrefix("dcterms", DCTerms.NS);
    model.setNsPrefix("dcat", DCAT.NS);
    model.setNsPrefix("owl", OWL2.NS);
    model.setNsPrefix(ShaclAnnotations.PREFIX, ShaclAnnotations.NAMESPACE);
  }
}
