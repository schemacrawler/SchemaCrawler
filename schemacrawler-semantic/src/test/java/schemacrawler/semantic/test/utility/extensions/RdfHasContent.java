/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.test.utility.extensions;

import static java.util.Objects.requireNonNull;
import static org.junit.jupiter.api.Assertions.fail;
import static us.fatehi.test.utility.TestUtility.buildDirectory;
import static us.fatehi.test.utility.TestUtility.deleteIfPossible;
import static us.fatehi.test.utility.TestUtility.moveTestOutputToExpected;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.file.Path;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import org.apache.jena.riot.RDFParser;
import org.hamcrest.BaseMatcher;
import org.hamcrest.Description;
import us.fatehi.test.utility.TestOutputStream;
import us.fatehi.test.utility.extensions.ResultsResource;

/**
 * The counterpart of {@code FileHasContent} for Turtle. It compares graphs and not lines, so that
 * order, blank node labels and comments do not matter. On a mismatch, it moves the actual output
 * under the test output directory, from where it can be copied over the reference file.
 */
public class RdfHasContent extends BaseMatcher<ResultsResource> {

  public static RdfHasContent hasSameGraphAs(final ResultsResource classpathTestResource) {
    return new RdfHasContent(classpathTestResource);
  }

  public static ResultsResource outputOf(final Model model) throws IOException {
    requireNonNull(model, "No model provided");
    final TestOutputStream out = new TestOutputStream();
    try (out) {
      RDFDataMgr.write(out, model, RDFFormat.TURTLE_BLOCKS);
    }
    return ResultsResource.fromFilePath(out.getFilePath());
  }

  private static Model read(final ResultsResource results) throws IOException {
    final Model model = ModelFactory.createDefaultModel();
    try (final Reader reader = results.openNewReader()) {
      final StringWriter text = new StringWriter();
      reader.transferTo(text);
      RDFParser.fromString(text.toString(), Lang.TURTLE).parse(model);
    }
    return model;
  }

  private final ResultsResource expectedResults;
  // Mutable state, per match run
  private String failure;

  private RdfHasContent(final ResultsResource expectedResults) {
    this.expectedResults = requireNonNull(expectedResults, "No expected results provided");
  }

  @Override
  public void describeMismatch(final Object item, final Description description) {
    description.appendText(failure);
  }

  /** This message is shown in the expected section of the failure. */
  @Override
  public void describeTo(final Description description) {
    description.appendText("graph of ").appendValue(expectedResults);
  }

  @Override
  public boolean matches(final Object actualValue) {
    try {
      if (!(actualValue instanceof final ResultsResource actualResults)) {
        return fail("No test output provided");
      }

      final Path actualFilePath = Path.of(actualResults.getResourceString());
      final boolean matches =
          expectedResults.isAvailable()
              && read(actualResults).isIsomorphicWith(read(expectedResults));
      if (!matches) {
        moveActualToExpected(actualFilePath);
        // Print failures for easy reading of build log
        System.err.println(failure);
      }
      deleteIfPossible(actualFilePath);
      return matches;

    } catch (final Exception e) {
      return fail(e);
    }
  }

  private void moveActualToExpected(final Path actualFilePath) throws Exception {
    final String reason =
        expectedResults.isAvailable() ? "graphs differ" : "reference file is not available";
    final Path testOutputTargetFilePath =
        moveTestOutputToExpected(actualFilePath, expectedResults.getResourceString());
    final String relativePathToTestResultsOutput =
        buildDirectory()
            .getParent()
            .getParent()
            .relativize(testOutputTargetFilePath)
            .toString()
            .replace('\\', '/');
    failure = "%s%n>> Actual output in:%n%s".formatted(reason, relativePathToTestResultsOutput);
  }
}
