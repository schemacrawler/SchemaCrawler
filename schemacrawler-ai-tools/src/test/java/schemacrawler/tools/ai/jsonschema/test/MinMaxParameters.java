/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Negative;
import jakarta.validation.constraints.NegativeOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record MinMaxParameters(
    @Min(2) int minIntegerValue,
    @Min(2) double minNumberValue,
    @Max(3) int maxIntegerValue,
    @Min(3) double maxNumberValue,
    @Positive int posIntegerValue,
    @Positive double posNumberValue,
    @PositiveOrZero int pos0IntegerValue,
    @PositiveOrZero double pos0NumberValue,
    @Negative int negIntegerValue,
    @Negative double negNumberValue,
    @NegativeOrZero int neg0IntegerValue,
    @NegativeOrZero double neg0NumberValue) {}
