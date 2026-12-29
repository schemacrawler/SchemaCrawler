/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.cli;

import java.io.PrintWriter;
import java.util.logging.Level;
import us.fatehi.utility.logging.LoggingConfig;
import us.fatehi.utility.readconfig.EnvironmentVariableConfig;

/**
 * Main class of {@code scaitools}. The Java version is checked before any SchemaCrawler class is
 * loaded, so this class is compiled for an older Java than it needs, and must not refer to
 * SchemaCrawler classes before the check.
 */
public final class ScaitoolsMain {

  private static final int MINIMUM_JAVA_VERSION = 25;

  public static void main(final String[] args) {
    final PrintWriter err = new PrintWriter(System.err, true);
    if (!isSupportedJava(Runtime.version().feature(), err)) {
      System.exit(1);
    }

    // Log to standard error, so that standard output carries only the result
    new LoggingConfig(Level.WARNING);

    final int exitCode =
        ScaitoolsCommand.execute(
            new PrintWriter(System.out, true),
            err,
            (EnvironmentVariableConfig) System::getenv,
            args);
    System.exit(exitCode);
  }

  static boolean isSupportedJava(final int javaVersion, final PrintWriter err) {
    if (javaVersion >= MINIMUM_JAVA_VERSION) {
      return true;
    }
    err.println(
        "scaitools needs Java %d or later, but found Java %d"
            .formatted(MINIMUM_JAVA_VERSION, javaVersion));
    return false;
  }

  private ScaitoolsMain() {
    // Prevent instantiation
  }
}
