/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.model.implementation;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.semantic.generate.HeaderFacetBuilder;
import schemacrawler.semantic.generate.ObjectTypesFacetBuilder;
import schemacrawler.semantic.generate.ShapesFacetBuilder;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.semantic.model.SemanticModel;
import us.fatehi.utility.Builder;

/**
 * Builds a {@link SemanticModel} from a catalog. The catalog may be a catalog projection; the
 * builder uses only the catalog, so it needs no database connection, and it does not change it. A
 * schema that has no table in the catalog is left out.
 */
public final class SemanticModelBuilder implements Builder<SemanticModel> {

  /**
   * Creates a builder, with the default base IRI and all facets.
   *
   * @param catalog Catalog or catalog projection
   * @return New builder
   */
  public static SemanticModelBuilder builder(final Catalog catalog) {
    return new SemanticModelBuilder(catalog);
  }

  private final Catalog catalog;
  private String baseIri;
  private String title;
  private Set<SemanticFacet> facets;

  private SemanticModelBuilder(final Catalog catalog) {
    this.catalog = requireNonNull(catalog, "No catalog provided");
    baseIri = SemanticOptionsBuilder.DEFAULT_BASE_IRI;
    title = "";
    facets = EnumSet.allOf(SemanticFacet.class);
  }

  /** Builds only the requested facets, so the others are not computed. */
  @Override
  public SemanticModel build() {
    final Map<SemanticFacet, Model> graphs = new EnumMap<>(SemanticFacet.class);
    final Map<Schema, Collection<Table>> tablesBySchema = tablesBySchema();

    if (facets.contains(SemanticFacet.header)) {
      graphs.put(
          SemanticFacet.header,
          new HeaderFacetBuilder(baseIri, title, catalog, tablesBySchema.keySet()).build());
    }
    if (facets.contains(SemanticFacet.object_types)) {
      graphs.put(SemanticFacet.object_types, new ObjectTypesFacetBuilder().build());
    }
    if (facets.contains(SemanticFacet.shapes)) {
      graphs.put(SemanticFacet.shapes, new ShapesFacetBuilder(baseIri, tablesBySchema).build());
    }
    return new ImmutableSemanticModel(baseIri, graphs);
  }

  /**
   * Sets the base IRI of the Direct Mapping IRIs.
   *
   * @param baseIri Base IRI; a trailing slash is added when missing
   * @return Builder
   */
  public SemanticModelBuilder withBaseIri(final String baseIri) {
    requireNonNull(baseIri, "No base IRI provided");
    if (isBlank(baseIri)) {
      throw new IllegalArgumentException("No base IRI provided");
    }
    final String trimmed = baseIri.trim();
    this.baseIri = trimmed.endsWith("/") ? trimmed : trimmed + "/";
    return this;
  }

  /**
   * Sets the facets to build.
   *
   * @param facets Facets, at least one; the order does not matter
   * @return Builder
   */
  public SemanticModelBuilder withFacets(final Collection<SemanticFacet> facets) {
    requireNonNull(facets, "No facets provided");
    if (facets.isEmpty()) {
      throw new IllegalArgumentException("No facets provided");
    }
    this.facets = EnumSet.copyOf(facets);
    return this;
  }

  /**
   * Sets the title, which labels the ontology header.
   *
   * @param title Title, may be blank
   * @return Builder
   */
  public SemanticModelBuilder withTitle(final String title) {
    this.title = trimToEmpty(title);
    return this;
  }

  private Map<Schema, Collection<Table>> tablesBySchema() {
    final Map<Schema, Collection<Table>> tablesBySchema = new LinkedHashMap<>();
    for (final Schema schema : catalog.getSchemas()) {
      final Collection<Table> tables = catalog.getTables(schema);
      if (!tables.isEmpty()) {
        tablesBySchema.put(schema, tables);
      }
    }
    return tablesBySchema;
  }
}
