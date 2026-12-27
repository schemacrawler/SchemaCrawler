/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.lint;

import static java.util.Objects.requireNonNull;

import java.io.Serializable;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import schemacrawler.schema.AttributedObject;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.NamedObject;
import schemacrawler.tools.command.AbstractCommand;
import schemacrawler.tools.lint.config.LinterConfig;
import schemacrawler.tools.options.Config;
import us.fatehi.utility.property.PropertyName;
import us.fatehi.utility.string.StringFormat;

/**
 * Evaluates a catalog and creates lints. This base class has core functionality for maintaining
 * state, but not for visiting a catalog. Includes code for dispatching a linter.
 */
public abstract class AbstractLinter extends AbstractCommand<LinterConfig> implements Linter {

  private static final Logger LOGGER = Logger.getLogger(AbstractLinter.class.getName());

  private final UUID linterInstanceId;
  private final LintCollector lintCollector;
  private LintSeverity severity;
  private int threshold;
  private int lintCount;

  protected AbstractLinter(final PropertyName linterName, final LintCollector lintCollector) {
    super(requireNonNull(linterName, "Linter name not provided"));
    linterInstanceId = UUID.randomUUID();
    this.lintCollector = requireNonNull(lintCollector, "Lint collector cannot be null");

    severity = LintSeverity.medium; // default value
    threshold = Integer.MAX_VALUE; // default value
  }

  @Override
  public void configure(final LinterConfig linterConfig) {
    super.configure(linterConfig);
    setSeverity(linterConfig.getSeverity());
    threshold = linterConfig.getThreshold();
    configure(linterConfig.getConfig());
  }

  /**
   * @{@inheritDoc}
   */
  @Override
  public final boolean exceedsThreshold() {
    return lintCount > threshold;
  }

  /**
   * @{@inheritDoc}
   */
  @Override
  public final int getLintCount() {
    return lintCount;
  }

  /**
   * @{@inheritDoc}
   */
  @Override
  public String getLinterId() {
    return getCommandName().getName();
  }

  /**
   * @{@inheritDoc}
   */
  @Override
  public final String getLinterInstanceId() {
    return linterInstanceId.toString();
  }

  /**
   * @{@inheritDoc}
   */
  @Override
  public final LintSeverity getSeverity() {
    return severity;
  }

  /**
   * Gets a brief summary of this linter. Needs to be overridden.
   *
   * @return Brief summary of this linter
   */
  @Override
  public abstract String getSummary();

  /**
   * @{@inheritDoc}
   */
  @Override
  public final String toString() {
    return "%s [%s] - %s".formatted(getLinterInstanceId(), getSeverity(), getSummary());
  }

  /**
   * Reports that this linter could not check the database. The report has the failure as a catalog
   * lint, but it is not counted, so it cannot exceed the linter's threshold.
   *
   * @param message Why the check failed
   */
  protected final void addFailureLint(final String message) {
    LOGGER.log(Level.WARNING, new StringFormat("Linter <%s> failed: %s", getLinterId(), message));
    lintCollector.addLint(
        getCatalog(),
        new Lint<>(
            getLinterId(),
            getLinterInstanceId(),
            ConceptualObjectType.catalog,
            getCatalog(),
            getSeverity(),
            "%s: %s".formatted(getSummary(), message),
            null));
  }

  protected final <N extends NamedObject & AttributedObject, V extends Serializable> void addLint(
      final ConceptualObjectType objectType,
      final N namedObject,
      final String message,
      final V value) {
    LOGGER.log(
        Level.FINE, new StringFormat("Found lint for %s: %s --> %s", namedObject, message, value));
    if (lintCollector != null) {
      final Lint<V> lint =
          new Lint<>(
              getLinterId(),
              getLinterInstanceId(),
              objectType,
              namedObject,
              getSeverity(),
              message,
              value);
      lintCollector.addLint(namedObject, lint);
      lintCount = lintCount + 1;
    }
  }

  /**
   * Adds a lint.
   *
   * @deprecated Use {@link #addLint(ConceptualObjectType, NamedObject, String, Serializable)}.
   */
  @Deprecated(since = "18.1.1", forRemoval = true)
  @SuppressWarnings("removal")
  protected final <N extends NamedObject & AttributedObject, V extends Serializable> void addLint(
      final LintObjectType objectType, final N namedObject, final String message, final V value) {
    requireNonNull(objectType, "Named object type not provided");
    if (objectType == LintObjectType.unknown) {
      throw new IllegalArgumentException("Named object type not known");
    }
    addLint(ConceptualObjectType.valueOf(objectType.name()), namedObject, message, value);
  }

  /**
   * Allows subclasses to configure themselves with custom parameters. Can be overridden.
   *
   * @param config Custom configuration
   */
  protected void configure(final Config config) {
    // To be overridden by subclass if they need custom parameters
  }

  /**
   * Set the severity of the lints created by this linter.
   *
   * @param severity Severity to set. No changes are made if the parameter is null.
   */
  protected final void setSeverity(final LintSeverity severity) {
    if (severity != null) {
      this.severity = severity;
    }
  }
}
