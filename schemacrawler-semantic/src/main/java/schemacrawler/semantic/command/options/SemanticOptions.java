/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command.options;

import static java.util.Objects.requireNonNull;

import schemacrawler.tools.command.CommandOptions;

/**
 * Options of the {@code shacl} command. This type has no Jena type, so that it loads on a Java 17
 * runtime.
 *
 * @param baseIri Base IRI of the Direct Mapping IRIs, absolute, without a fragment, and ending with
 *     a slash
 */
public record SemanticOptions(String baseIri) implements CommandOptions {

  public SemanticOptions {
    requireNonNull(baseIri, "No base IRI provided");
  }
}
