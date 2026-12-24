package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.NamedObjectKey;

class DatabaseObjectVertexIdTest {

  @Test
  void distinguishesTypesWithTheSameKey() {
    final NamedObjectKey key = new NamedObjectKey("PUBLIC", "ORDERS");
    final DatabaseObjectVertexId table =
        new DatabaseObjectVertexId(key, ConceptualObjectType.table);
    final DatabaseObjectVertexId view = new DatabaseObjectVertexId(key, ConceptualObjectType.view);

    assertThat(table, is(not(view)));
    final DatabaseObjectVertexId equivalent =
        new DatabaseObjectVertexId(key, ConceptualObjectType.table);
    assertThat(table, is(equivalent));
    assertThat(table.hashCode(), is(equivalent.hashCode()));
  }
}
