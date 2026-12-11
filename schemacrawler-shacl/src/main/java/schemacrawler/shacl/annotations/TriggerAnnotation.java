/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.annotations;

import java.util.function.Function;
import schemacrawler.schema.EventManipulationType;
import schemacrawler.schema.Trigger;

/** Annotations of a trigger. */
public enum TriggerAnnotation implements ShaclAnnotation<Trigger> {
  triggerEvent(TriggerAnnotation::events),
  triggerTiming(TriggerAnnotation::timing);

  private final Function<Trigger, Object> extractor;

  TriggerAnnotation() {
    this(null);
  }

  TriggerAnnotation(final Function<Trigger, Object> extractor) {
    this.extractor = extractor;
  }

  @Override
  public Function<Trigger, Object> extractor() {
    return extractor;
  }

  private static Object events(final Trigger trigger) {
    if (trigger.getEventManipulationTypes() == null) {
      return null;
    }
    return trigger.getEventManipulationTypes().stream()
        .map(EventManipulationType::toString)
        .toList();
  }

  private static Object timing(final Trigger trigger) {
    final Object timing = trigger.getConditionTiming();
    if (timing == null || "unknown".equalsIgnoreCase(timing.toString())) {
      return null;
    }
    return timing.toString();
  }
}
