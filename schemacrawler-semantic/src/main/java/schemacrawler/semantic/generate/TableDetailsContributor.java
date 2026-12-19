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

/**
 * Adds one kind of detail to the node of a table that is already in the shared model, such as its
 * columns, foreign keys, keys or constraints.
 */
interface TableDetailsContributor {

  /**
   * Adds the details of a table.
   *
   * @param table Table or view
   * @param tableNode Node of the table, which the details are added to
   */
  void contribute(final Table table, final Resource tableNode);
}
