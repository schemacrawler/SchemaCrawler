/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StringLengthParameters(
    @Size(min = 2) String minValue,
    @Size(max = 3) String maxValue,
    @Size(min = 2, max = 3) String lenValue,
    @NotBlank String notBlankValue) {}
