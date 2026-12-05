/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.importance.report;

import static java.util.Objects.requireNonNull;
import static us.fatehi.utility.Utility.requireNotBlank;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import java.util.UUID;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.vocabulary.TermUsage;

/**
 * One detected table cluster entry in an importance report.
 *
 * @param id identifier of the cluster
 * @param anchorVertexId vertex ID of the anchor table
 * @param anchorTableFullName full name of the anchor table
 * @param totalClusterSize number of resolved members, before the member list is shortened
 * @param memberVertexIds vertex IDs of the listed members
 * @param memberTableFullNames full names of the listed members
 * @param terms vocabulary terms used by the members of the cluster, each with the number of members
 *     that use it, which is empty when the vocabulary is not trusted
 */
public record ClusterReportEntry(
    UUID id,
    @JsonIgnore DatabaseObjectVertexId anchorVertexId,
    String anchorTableFullName,
    int totalClusterSize,
    @JsonIgnore List<DatabaseObjectVertexId> memberVertexIds,
    List<String> memberTableFullNames,
    List<TermUsage> terms) {

  public ClusterReportEntry {
    requireNonNull(id, "No table cluster id provided");
    requireNonNull(anchorVertexId, "No anchor vertex ID provided");
    requireNotBlank(anchorTableFullName, "No anchor table full name provided");
    requireNonNull(memberVertexIds, "No member vertex IDs provided");
    requireNonNull(memberTableFullNames, "No member table full names provided");
    requireNonNull(terms, "No terms provided");
    memberVertexIds = List.copyOf(memberVertexIds);
    memberTableFullNames = List.copyOf(memberTableFullNames);
    terms = List.copyOf(terms);
    if (totalClusterSize < 0) {
      throw new IllegalArgumentException("Total table cluster size cannot be negative");
    }
  }
}
