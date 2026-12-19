/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import org.apache.jena.rdf.model.Resource;
import schemacrawler.schema.Table;

/** Adds a table's shape details to the shared model. */
interface TableDetailsContributor {

  void contribute(final Table table, final Resource tableNode);
}
