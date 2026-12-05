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
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.TableImportance;
import schemacrawler.vocabulary.VocabularyTerm;

/**
 * One table or view in an importance report.
 *
 * @param tableVertexId vertex ID of the table or view
 * @param tableFullName full name of the table or view
 * @param tableImportance importance score, metrics, traits and counts of the table or view
 * @param terms vocabulary terms used by the table or view, in global rank order, which is empty
 *     when the vocabulary is not trusted
 */
public record ImportanceReportEntry(
    @JsonIgnore DatabaseObjectVertexId tableVertexId,
    String tableFullName,
    TableImportance tableImportance,
    List<VocabularyTerm> terms) {

  public ImportanceReportEntry {
    requireNonNull(tableVertexId, "No vertex ID provided");
    requireNotBlank(tableFullName, "No table name provided");
    requireNonNull(tableImportance, "No table importance provided");
    requireNonNull(terms, "No terms provided");
    terms = List.copyOf(terms);
  }
}
