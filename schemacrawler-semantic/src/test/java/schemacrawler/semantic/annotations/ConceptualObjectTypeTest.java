/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.annotations;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Column;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.TableReference;
import schemacrawler.schema.TableType;
import schemacrawler.schema.Trigger;

public class ConceptualObjectTypeTest {

  private static Optional<ConceptualObjectType> constraint(final TableConstraintType type) {
    final TableConstraint constraint = mock(TableConstraint.class);
    when(constraint.getType()).thenReturn(type);
    return ConceptualObjectType.of(constraint);
  }

  private static Optional<ConceptualObjectType> table(final String tableType) {
    final Table table = mock(Table.class);
    when(table.getTableType()).thenReturn(new TableType(tableType));
    return ConceptualObjectType.of(table);
  }

  @Test
  public void constraints() {
    assertThat(
        constraint(TableConstraintType.primary_key),
        is(Optional.of(ConceptualObjectType.primary_key)));
    assertThat(
        constraint(TableConstraintType.unique), is(Optional.of(ConceptualObjectType.unique_key)));
    assertThat(
        constraint(TableConstraintType.alternate_key),
        is(Optional.of(ConceptualObjectType.unique_key)));
    assertThat(
        constraint(TableConstraintType.check),
        is(Optional.of(ConceptualObjectType.check_constraint)));
    assertThat(
        constraint(TableConstraintType.unknown),
        is(Optional.of(ConceptualObjectType.table_constraint)));
    assertThat(constraint(null), is(Optional.of(ConceptualObjectType.table_constraint)));
    final PrimaryKey primaryKey = mock(PrimaryKey.class);
    when(primaryKey.getType()).thenReturn(TableConstraintType.primary_key);
    assertThat(
        ConceptualObjectType.of(primaryKey), is(Optional.of(ConceptualObjectType.primary_key)));
  }

  @Test
  public void everyConceptHasAnIri() {
    assertThat(ConceptualObjectType.values().length, is(14));
    assertThat(
        ConceptualObjectType.primary_key.iri(),
        is("https://www.schemacrawler.com/ns/concept#primary_key"));
    assertThat(ConceptualObjectType.NAMESPACE, is("https://www.schemacrawler.com/ns/concept#"));
    assertThat(ConceptualObjectType.PREFIX, is("scc"));
  }

  @Test
  public void namedObjects() {
    assertThat(
        ConceptualObjectType.of(mock(Column.class)), is(Optional.of(ConceptualObjectType.column)));
    assertThat(
        ConceptualObjectType.of(mock(Index.class)), is(Optional.of(ConceptualObjectType.index)));
    assertThat(
        ConceptualObjectType.of(mock(Trigger.class)),
        is(Optional.of(ConceptualObjectType.trigger)));
  }

  @Test
  public void references() {
    assertThat(
        ConceptualObjectType.of(mock(ForeignKey.class)),
        is(Optional.of(ConceptualObjectType.foreign_key)));
    assertThat(
        ConceptualObjectType.of(mock(TableReference.class)),
        is(Optional.of(ConceptualObjectType.table_reference)));
  }

  @Test
  public void tablesAndViews() {
    assertThat(table("table"), is(Optional.of(ConceptualObjectType.table)));
    assertThat(table("view"), is(Optional.of(ConceptualObjectType.view)));
  }

  @Test
  public void unknownObject() {
    assertThat(ConceptualObjectType.of(null), is(Optional.empty()));
  }
}
