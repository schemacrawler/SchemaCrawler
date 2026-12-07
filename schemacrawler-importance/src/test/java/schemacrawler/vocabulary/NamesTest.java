/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.vocabulary;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.NamedObjectKey;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

public class NamesTest {

  @Test
  @CaptureLogs
  public void addingBlankNameLogsWarningAndDoesNotAddName(final CapturedLogs logs) {
    final NamedObject object = mock(NamedObject.class);
    when(object.key()).thenReturn(new NamedObjectKey("PUBLIC", "BLANK"));
    when(object.getName()).thenReturn("");
    final Names.Builder builder = Names.builder();
    builder.add(ObjectKind.TABLE, object);

    final Names names = builder.build();
    final List<String> warningMessages = logs.forLogger(Names.class).messages(Level.WARNING);

    assertThat(warningMessages, hasSize(1));
    assertThat(warningMessages.get(0), containsString("No name for"));
    assertThat(names.items(), is(empty()));
  }
}
