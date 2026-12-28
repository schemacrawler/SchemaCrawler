/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.ai.jsonschema.test;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public record FormatTypesParameters(
    URI uriValue,
    LocalDate dateValue,
    OffsetDateTime offsetDateTimeValue,
    java.util.Date utilDateValue,
    LocalDateTime localDateTimeValue,
    URI[] uriArray,
    LocalDate[] dateArray,
    OffsetDateTime[] dateTimeArray) {}
