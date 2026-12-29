/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class ScaitoolsMainTest {

  @Test
  @DisplayName("Java 21 is refused, with the versions needed and found")
  public void java21() {
    final StringWriter err = new StringWriter();

    final boolean isSupported = ScaitoolsMain.isSupportedJava(21, new PrintWriter(err, true));

    assertThat(isSupported, is(false));
    assertThat(err.toString(), containsString("Java 25"));
    assertThat(err.toString(), containsString("Java 21"));
  }

  @Test
  @DisplayName("Java 25 is accepted")
  public void java25() {
    final StringWriter err = new StringWriter();

    final boolean isSupported = ScaitoolsMain.isSupportedJava(25, new PrintWriter(err, true));

    assertThat(isSupported, is(true));
    assertThat(err.toString(), is(""));
  }
}
