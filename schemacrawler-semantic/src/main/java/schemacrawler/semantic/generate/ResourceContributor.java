/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

/** Contributes the nodes of one kind of resource to the shared model. */
interface ResourceContributor {

  /** Adds the resource and its properties to the shared model. */
  void contribute();
}
