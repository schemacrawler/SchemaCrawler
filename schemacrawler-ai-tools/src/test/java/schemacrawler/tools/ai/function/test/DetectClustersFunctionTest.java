/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.function.test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.TableCluster;
import schemacrawler.importance.model.implementation.ImportanceModelBuilder;
import schemacrawler.tools.ai.functions.DetectClustersFunctionDefinition;
import schemacrawler.tools.ai.functions.DetectClustersFunctionParameters;
import schemacrawler.tools.ai.tools.FunctionExecutor;
import schemacrawler.tools.ai.tools.JsonFunctionReturn;
import tools.jackson.databind.JsonNode;

public class DetectClustersFunctionTest extends AbstractFunctionTest {

  @Test
  public void parameterDefaults() {
    final DetectClustersFunctionParameters defaultParameters =
        new DetectClustersFunctionParameters();
    final DetectClustersFunctionParameters nullParameters =
        new DetectClustersFunctionParameters(null, null, null);

    assertThat(defaultParameters.tableName(), is(""));
    assertThat(defaultParameters.maxClusters(), is(5));
    assertThat(defaultParameters.maxClusterSize(), is(5));
    assertThat(nullParameters.tableName(), is(""));
    assertThat(nullParameters.maxClusters(), is(5));
    assertThat(nullParameters.maxClusterSize(), is(5));
  }

  @Test
  public void defaultLimits() throws Exception {
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();
    final JsonNode result =
        execute(new DetectClustersFunctionParameters(), importanceModel).getResult();
    final JsonNode tableClusters = result.get("table_clusters");

    assertThat(tableClusters.size(), greaterThan(0));
    assertThat(tableClusters.size(), is(Math.min(5, importanceModel.getTableClusters().size())));
    assertThat(result.size(), is(1));
    for (final JsonNode tableCluster : tableClusters) {
      assertThat(tableCluster.has("id"), is(true));
      assertThat(tableCluster.has("anchor_vertex_id"), is(false));
      assertThat(tableCluster.has("anchor_table_full_name"), is(true));
      assertThat(tableCluster.has("total_cluster_size"), is(true));
      assertThat(tableCluster.has("member_vertex_ids"), is(false));
      assertThat(tableCluster.get("member_table_full_names").size(), lessThanOrEqualTo(5));
    }
  }

  @Test
  public void filtersOnAnyFullMemberName() throws Exception {
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();
    final TableCluster expectedTableCluster =
        importanceModel.getTableClusters().stream()
            .filter(tableCluster -> tableCluster.memberVertexIds().size() > 1)
            .findFirst()
            .orElse(importanceModel.getTableClusters().get(0));
    final DatabaseObjectVertexId matchingMember =
        expectedTableCluster
            .memberVertexIds()
            .get(expectedTableCluster.memberVertexIds().size() - 1);
    final String matchingFullName =
        importanceModel.lookupByVertexId(matchingMember).orElseThrow().getFullName();

    final JsonNode tableClusters =
        execute(
                new DetectClustersFunctionParameters(Pattern.quote(matchingFullName), 5, 1),
                importanceModel)
            .getResult()
            .get("table_clusters");

    assertThat(tableClusters.size(), is(1));
    assertThat(tableClusters.get(0).get("id").asString(), is(expectedTableCluster.id().toString()));
    assertThat(
        tableClusters.get(0).get("total_cluster_size").asInt(),
        is(expectedTableCluster.memberVertexIds().size()));
    assertThat(tableClusters.get(0).has("member_vertex_ids"), is(false));
  }

  @Test
  public void appliesIndependentLimitsAndUnlimitedValues() throws Exception {
    final ImportanceModel importanceModel = ImportanceModelBuilder.builder(catalog).build();

    final JsonNode limited =
        execute(new DetectClustersFunctionParameters("", 1, 1), importanceModel)
            .getResult()
            .get("table_clusters");
    assertThat(limited.size(), is(1));
    assertThat(limited.get(0).has("member_vertex_ids"), is(false));
    assertThat(limited.get(0).get("member_table_full_names").size(), is(1));
    assertThat(limited.get(0).get("total_cluster_size").asInt(), greaterThan(0));

    // A negative limit means unlimited - all table clusters, and all of their members, are
    // returned.
    final JsonNode unlimited =
        execute(new DetectClustersFunctionParameters("", -1, -1), importanceModel)
            .getResult()
            .get("table_clusters");
    assertThat(unlimited.size(), is(importanceModel.getTableClusters().size()));
    for (final JsonNode tableCluster : unlimited) {
      assertThat(tableCluster.has("member_vertex_ids"), is(false));
      assertThat(
          tableCluster.get("member_table_full_names").size(),
          is(tableCluster.get("total_cluster_size").asInt()));
    }

    // A zero limit on the number of table clusters means no results, not unlimited. Empty
    // collections are omitted from the JSON output, so "table_clusters" is absent altogether.
    final JsonNode noneResult =
        execute(new DetectClustersFunctionParameters("", 0, -1), importanceModel).getResult();
    assertThat(noneResult.has("table_clusters"), is(false));
  }

  private JsonFunctionReturn execute(
      final DetectClustersFunctionParameters parameters, final ImportanceModel importanceModel)
      throws Exception {
    final FunctionExecutor<DetectClustersFunctionParameters> executor =
        new DetectClustersFunctionDefinition().newExecutor();
    executor.configure(parameters);
    executor.setCatalog(catalog);
    executor.setERModel(erModel);
    executor.setImportanceModel(importanceModel);
    return (JsonFunctionReturn) executor.call();
  }
}
