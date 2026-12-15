/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import schemacrawler.schemacrawler.exceptions.ExecutionRuntimeException;
import schemacrawler.semantic.command.options.SemanticOptionsBuilder;
import schemacrawler.tools.options.OutputOptionsBuilder;

/**
 * Written without Jena types and not tied to Java 21, so that it runs on every matrix leg. The
 * command fails on a simulated Java 17 before it needs a catalog, a generator or a renderer.
 */
public class SemanticCommandJavaVersionTest {

  private static SemanticCommand command(final int javaVersion, final Path outputFile) {
    final SemanticCommand command = new SemanticCommand(() -> javaVersion);
    command.setOutputOptions(
        OutputOptionsBuilder.builder()
            .withOutputFile(outputFile)
            .withOutputFormatValue("turtle")
            .toOptions());
    command.configure(SemanticOptionsBuilder.builder().toOptions());
    return command;
  }

  @Test
  public void java17FailsBeforeAnythingElse(@TempDir final Path tempDir) {
    final Path output = tempDir.resolve("shapes.ttl");
    // No catalog is set: a generator or renderer would fail differently, and the
    // check comes first
    final ExecutionRuntimeException e =
        assertThrows(ExecutionRuntimeException.class, () -> command(17, output).execute());

    assertThat(e.getMessage(), containsString("Java 21 or later"));
    assertThat(e.getMessage(), containsString("found Java 17"));
    assertThat(Files.exists(output), is(false));
  }

  @Test
  public void java20FailsToo(@TempDir final Path tempDir) {
    final ExecutionRuntimeException e =
        assertThrows(
            ExecutionRuntimeException.class,
            () -> command(20, tempDir.resolve("shapes.ttl")).execute());
    assertThat(e.getMessage(), containsString("found Java 20"));
  }

  @Test
  public void java21And25PassTheCheck(@TempDir final Path tempDir) {
    for (final int version : new int[] {21, 25}) {
      // Without a catalog the next check fails, which shows that the Java check
      // passed
      final ExecutionRuntimeException e =
          assertThrows(
              ExecutionRuntimeException.class,
              () -> command(version, tempDir.resolve("shapes.ttl")).execute());
      assertThat(e.getMessage().contains("Java 21 or later"), is(false));
    }
  }
}
