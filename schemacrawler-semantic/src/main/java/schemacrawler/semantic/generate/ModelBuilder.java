/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import org.apache.jena.rdf.model.Model;
import us.fatehi.utility.Builder;

/** Builds the model of one facet, as a graph that the caller owns. */
public interface ModelBuilder extends Builder<Model> {}
