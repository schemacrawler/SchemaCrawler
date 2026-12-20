package schemacrawler.importance.model.implementation;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static schemacrawler.test.utility.crawl.LightCatalogUtility.lightCatalog;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.jgrapht.Graph;
import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.ermodel.model.Entity;
import schemacrawler.ermodel.model.TableReferenceRelationship;
import schemacrawler.importance.model.DatabaseObjectVertexId;
import schemacrawler.importance.model.EdgeType;
import schemacrawler.importance.model.ImportanceModel;
import schemacrawler.importance.model.SchemaEdge;
import schemacrawler.importance.model.VertexUtility;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.NamedObjectKey;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Synonym;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableReference;
import schemacrawler.test.utility.crawl.LightTable;

/** Tests that inferred associations in the ER model become edges of the dependency graph. */
class ImplicitAssociationEdgesTest {

  private static Catalog catalog(final Table... tables) {
    return lightCatalog(List.of(tables), List.<Routine>of(), List.of(), List.<Synonym>of());
  }

  private static int edgesOfType(
      final Graph<DatabaseObjectVertexId, SchemaEdge> graph, final EdgeType edgeType) {
    return (int) graph.edgeSet().stream().filter(edge -> edge.getEdgeType() == edgeType).count();
  }

  /** An ER model that knows the association from both of its tables. */
  private static ERModel erModel(
      final TableReference association, final Table referencing, final Table referenced) {
    final TableReferenceRelationship relationship = mock(TableReferenceRelationship.class);
    when(relationship.getTableReference()).thenReturn(association);
    final Entity referencingEntity = mock(Entity.class);
    when(referencingEntity.getImplicitRelationships()).thenReturn(List.of(relationship));
    final Entity referencedEntity = mock(Entity.class);
    when(referencedEntity.getImplicitRelationships()).thenReturn(List.of(relationship));

    final ERModel erModel = mock(ERModel.class);
    when(erModel.lookupEntity(referencing)).thenReturn(Optional.of(referencingEntity));
    when(erModel.lookupEntity(referenced)).thenReturn(Optional.of(referencedEntity));
    when(erModel.getUnmodeledTableReferences()).thenReturn(Set.of());
    return erModel;
  }

  private static TableReference association(final Table referencing, final Table referenced) {
    final TableReference association = mock(TableReference.class);
    when(association.getForeignKeyTable()).thenReturn(referencing);
    when(association.getPrimaryKeyTable()).thenReturn(referenced);
    when(association.key()).thenReturn(new NamedObjectKey("IA_ORDERS_CUSTOMERS"));
    return association;
  }

  @Test
  void inferredAssociationBecomesOneEdge() {
    final LightTable customers = new LightTable("CUSTOMERS");
    final LightTable orders = new LightTable("ORDERS");
    final TableReference association = association(orders, customers);
    final ERModel erModel = erModel(association, orders, customers);

    final ImportanceModel importanceModel =
        ImportanceModelBuilder.builder(catalog(customers, orders)).withERModel(erModel).build();

    final Graph<DatabaseObjectVertexId, SchemaEdge> graph = importanceModel.getCatalogGraph();
    assertThat(graph.edgeSet().size(), is(1));
    assertThat(edgesOfType(graph, EdgeType.IMPLICIT_ASSOCIATION), is(1));
    final SchemaEdge edge = graph.edgeSet().iterator().next();
    assertThat(graph.getEdgeSource(edge), is(VertexUtility.createVertexId(orders)));
    assertThat(graph.getEdgeTarget(edge), is(VertexUtility.createVertexId(customers)));
    assertThat(edge.getReferenceKey(), is(association.key()));
  }

  @Test
  void inferredAssociationChangesTheScores() {
    final LightTable customers = new LightTable("CUSTOMERS");
    final LightTable orders = new LightTable("ORDERS");
    final ERModel erModel = erModel(association(orders, customers), orders, customers);
    final Catalog catalog = catalog(customers, orders);

    final int withoutInference =
        ImportanceModelBuilder.builder(catalog).build().getCatalogGraph().edgeSet().size();
    final int withInference =
        ImportanceModelBuilder.builder(catalog)
            .withERModel(erModel)
            .build()
            .getCatalogGraph()
            .edgeSet()
            .size();

    assertThat(withoutInference, is(0));
    assertThat(withInference, is(1));
  }

  @Test
  void noEdgeWithoutAnERModel() {
    final LightTable customers = new LightTable("CUSTOMERS");
    final LightTable orders = new LightTable("ORDERS");
    final Catalog catalog = catalog(customers, orders);

    final ImportanceModel withoutERModel = ImportanceModelBuilder.builder(catalog).build();
    final ImportanceModel withNullERModel =
        ImportanceModelBuilder.builder(catalog).withERModel(null).build();

    assertThat(edgesOfType(withoutERModel.getCatalogGraph(), EdgeType.IMPLICIT_ASSOCIATION), is(0));
    assertThat(
        edgesOfType(withNullERModel.getCatalogGraph(), EdgeType.IMPLICIT_ASSOCIATION), is(0));
  }

  @Test
  void noEdgeWhenTheERModelHasNoInferredAssociations() {
    final LightTable customers = new LightTable("CUSTOMERS");
    final LightTable orders = new LightTable("ORDERS");
    final ERModel erModel = mock(ERModel.class);
    when(erModel.lookupEntity(customers)).thenReturn(Optional.empty());
    when(erModel.lookupEntity(orders)).thenReturn(Optional.empty());

    final ImportanceModel importanceModel =
        ImportanceModelBuilder.builder(catalog(customers, orders)).withERModel(erModel).build();

    assertThat(importanceModel.getCatalogGraph().edgeSet().size(), is(0));
  }
}
