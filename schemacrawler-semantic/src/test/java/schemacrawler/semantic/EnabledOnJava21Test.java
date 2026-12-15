/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

import org.junit.jupiter.api.Test;

@EnabledOnJava21
public class EnabledOnJava21Test {

  @Test
  public void runsOnlyOnJava21OrLater() {
    assertThat(Runtime.version().feature(), greaterThanOrEqualTo(21));
  }
}
