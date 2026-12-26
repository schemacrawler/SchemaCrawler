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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.jena.rdf.model.Model;
import schemacrawler.schema.Catalog;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.semantic.generate.ConceptSchemeBuilder;
import schemacrawler.semantic.generate.ShapesFacetBuilder;
import schemacrawler.semantic.model.SemanticFacet;
import schemacrawler.semantic.model.SemanticModel;
import schemacrawler.utility.identity.ObjectId;
import us.fatehi.utility.Builder;

/**
 * Builds a {@link SemanticModel} from a catalog. The catalog may be a catalog projection; the
 * builder uses only the catalog, so it needs no database connection, and it does not change it. A
 * schema that has no table in the catalog is left out.
 */
public final class SemanticModelBuilder implements Builder<SemanticModel> {

  private static final Logger LOGGER = Logger.getLogger(SemanticModelBuilder.class.getName());

  /**
   * Creates a builder, with the default base IRI and database scope, and all facets.
   *
   * @param catalog Catalog or catalog projection
   * @return New builder
   */
  public static SemanticModelBuilder builder(final Catalog catalog) {
    return new SemanticModelBuilder(catalog);
  }

  private final Catalog catalog;
  private String baseIri;
  private String databaseScope;
  private List<SemanticFacet> facets;

  private SemanticModelBuilder(final Catalog catalog) {
    this.catalog = requireNonNull(catalog, "No catalog provided");
    baseIri = SemanticOptionsBuilder.DEFAULT_BASE_IRI;
    databaseScope = ObjectId.SCOPE;
    facets = List.of(SemanticFacet.values());
  }

  /**
   * Builds only the requested facets, so the others are not computed. Logs a warning when
   * identifiers are written with the local database scope.
   */
  @Override
  public SemanticModel build() {
    // Only the shapes facet has urn:dbcatalog identifiers
    if (ObjectId.SCOPE.equals(databaseScope) && facets.contains(SemanticFacet.shapes)) {
      LOGGER.log(
          Level.WARNING,
          "The urn:dbcatalog identifiers have the local database scope <*>, so they do not say"
              + " which database they belong to; set a database scope with --database-scope");
    }
    final Map<SemanticFacet, Model> graphs = new LinkedHashMap<>();
    for (final SemanticFacet facet : facets) {
      graphs.put(facet, buildFacet(facet));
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
   * Sets the database scope of the {@code urn:dbcatalog} identifier IRIs.
   *
   * @param databaseScope Scope, as {@link ObjectId#requireScope(String)} accepts it
   * @return Builder
   * @throws IllegalArgumentException If the scope is not valid
   */
  public SemanticModelBuilder withDatabaseScope(final String databaseScope) {
    this.databaseScope = ObjectId.requireScope(databaseScope);
    return this;
  }

  /**
   * Sets the facets to build.
   *
   * @param facets Facets, at least one; a facet listed twice counts once. The model reports them in
   *     the order listed, and writes the union in the order of {@link SemanticFacet}.
   * @return Builder
   */
  public SemanticModelBuilder withFacets(final Collection<SemanticFacet> facets) {
    requireNonNull(facets, "No facets provided");
    if (facets.isEmpty()) {
      throw new IllegalArgumentException("No facets provided");
    }
    this.facets = SemanticFacet.distinct(facets);
    return this;
  }

  private Model buildFacet(final SemanticFacet facet) {
    return switch (facet) {
      case concepts -> new ConceptSchemeBuilder().build();
      case shapes -> new ShapesFacetBuilder(baseIri, databaseScope, catalog).build();
    };
  }
}
