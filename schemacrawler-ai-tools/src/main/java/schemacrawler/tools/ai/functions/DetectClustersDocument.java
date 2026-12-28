/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.functions;

import java.util.List;
import schemacrawler.importance.report.ClusterReportEntry;

record DetectClustersDocument(List<ClusterReportEntry> tableClusters) {}
