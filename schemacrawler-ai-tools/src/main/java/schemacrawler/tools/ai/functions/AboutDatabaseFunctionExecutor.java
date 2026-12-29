/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.functions;

import static schemacrawler.tools.ai.utility.JsonUtility.mapper;
import static us.fatehi.utility.Utility.isBlank;

import java.util.List;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.loader.catalog.summary.CatalogStats.SchemaStats;
import schemacrawler.loader.catalog.summary.CatalogStatsUtility;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.CrawlInfo;
import schemacrawler.schema.DatabaseInfo;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import schemacrawler.tools.ai.tools.NoParameters;
import schemacrawler.tools.ai.tools.base.AbstractJsonFunctionExecutor;
import schemacrawler.tools.ai.utility.VocabularyTerms;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import us.fatehi.utility.jdbc.serverfingerprint.DatabaseServerFingerprint;
import us.fatehi.utility.jdbc.serverfingerprint.FingerprintConfidence;
import us.fatehi.utility.property.Property;
import us.fatehi.utility.property.PropertyName;

public final class AboutDatabaseFunctionExecutor
    extends AbstractJsonFunctionExecutor<NoParameters> {

  protected AboutDatabaseFunctionExecutor(final PropertyName functionName) {
    super(functionName);
  }

  @Override
  public JsonFunctionReturn call() {
    // Describes the whole database, so the baseline catalog is used, not a selection
    final Catalog catalog = getCatalog();
    final DatabaseInfo databaseInfo = catalog.getDatabaseInfo();

    final ObjectNode aboutDatabase = mapper.createObjectNode();
    aboutDatabase.set("database_server", databaseServer(catalog));

    final ArrayNode serverInfo = aboutDatabase.putArray("server_info");
    for (final Property property : databaseInfo.getServerInfo()) {
      if (property == null || property.getValue() == null) {
        continue;
      }
      final ObjectNode propertyNode = serverInfo.addObject();
      propertyNode.put("name", property.getName());
      propertyNode.put("description", property.getDescription());
      propertyNode.put("value", property.getValue().toString());
    }

    final List<SchemaStats> schemaStats = CatalogStatsUtility.schemaStatsFrom(catalog);
    if (schemaStats != null && !schemaStats.isEmpty()) {
      aboutDatabase.set("schemas", mapper.valueToTree(schemaStats));
    }

    final ImportanceModel importanceModel = getImportanceModel();
    if (importanceModel != null) {
      VocabularyTerms.addTerms(aboutDatabase, importanceModel.getVocabulary());
    }

    return new JsonFunctionReturn(aboutDatabase)
        .withSummary("Returned %s".formatted(databaseInfo.getDatabaseProductName()));
  }

  @Override
  protected SchemaCrawlerOptions createSchemaCrawlerOptions() {
    return SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions();
  }

  /** Database product, and the server fingerprint when it is reliable. */
  private ObjectNode databaseServer(final Catalog catalog) {
    final ObjectNode databaseServer = mapper.createObjectNode();

    final DatabaseInfo databaseInfo = catalog.getDatabaseInfo();
    if (!isBlank(databaseInfo.getDatabaseProductName())) {
      final ObjectNode product = databaseServer.putObject("database_product");
      product.put("name", databaseInfo.getDatabaseProductName());
      product.put("version", databaseInfo.getDatabaseProductVersion());
    }

    final CrawlInfo crawlInfo = catalog.getCrawlInfo();
    if (crawlInfo != null) {
      final DatabaseServerFingerprint fingerprint = crawlInfo.getDatabaseServerFingerprint();
      if (fingerprint != null && fingerprint.confidence() == FingerprintConfidence.HIGH) {
        databaseServer.set("database_server_fingerprint", mapper.valueToTree(fingerprint));
      }
    }

    return databaseServer;
  }
}
