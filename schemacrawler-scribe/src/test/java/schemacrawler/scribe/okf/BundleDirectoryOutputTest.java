/*
 * SchemaCrawler Scribe
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.scribe.okf;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

public class BundleDirectoryOutputTest {

  @Test
  @CaptureLogs
  public void resolveRejectsPathThatEscapesRoot(
      @TempDir final Path tempDir, final CapturedLogs logs) throws Exception {
    try (final BundleDirectoryOutput output = new BundleDirectoryOutput(tempDir, true)) {
      assertThrows(UncheckedIOException.class, () -> output.toWrite("../outside.md"));
    }
    assertThat(logs.contains(Level.INFO, "Scribe bundle created in <"), is(true));
  }

  @Test
  @CaptureLogs
  public void zipCleanupFailureIsLoggedAndSkipped(
      @TempDir final Path tempDir, final CapturedLogs logs) throws Exception {
    final Path zipFile = tempDir.resolve("bundle.zip");
    final BundleDirectoryOutput output = new BundleDirectoryOutput(zipFile, false);
    final Path rootDirectory = Path.of(output.toString());
    output.toWrite("sub/file.md");
    final Path subDirectory = rootDirectory.resolve("sub");
    final Path file = subDirectory.resolve("file.md");
    Files.writeString(file, "content");

    // Read-only files block deletion on Windows, and read-only directories block it on POSIX
    file.toFile().setWritable(false);
    subDirectory.toFile().setWritable(false);

    boolean deletionBlocked;
    try {
      // Closing the bundle zips it, and cleanup failure must not fail the close
      output.close();
      deletionBlocked = Files.exists(file);
    } finally {
      subDirectory.toFile().setWritable(true);
      file.toFile().setWritable(true);
      deleteRecursively(rootDirectory);
    }

    assumeTrue(deletionBlocked, "File permissions are not enforced for this user");
    assertThat(Files.size(zipFile) > 0, is(true));
    assertThat(logs.contains(Level.WARNING, "Could not delete <"), is(true));
  }

  private void deleteRecursively(final Path directory) throws IOException {
    if (!Files.exists(directory)) {
      return;
    }
    try (final Stream<Path> paths = Files.walk(directory)) {
      paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
    }
  }
}
