/*
 * SchemaCrawler SHACL
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.shacl.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static schemacrawler.shacl.generate.MockMetadata.BASE;
import static schemacrawler.shacl.generate.MockMetadata.model;
import static schemacrawler.shacl.generate.MockMetadata.table;
import static schemacrawler.shacl.generate.MockMetadata.tableConstraint;
import static schemacrawler.shacl.generate.MockMetadata.trigger;

import java.util.Set;
import java.util.logging.Level;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.vocabulary.DCTerms;
import org.apache.jena.vocabulary.RDFS;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.ConditionTimingType;
import schemacrawler.schema.EventManipulationType;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.schema.Trigger;
import schemacrawler.shacl.EnabledOnJava21;
import schemacrawler.shacl.vocabulary.ShaclAnnotations;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class ConstraintBuilderTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";

  private Model model;
  private ConstraintBuilder builder;
  private Resource tableNode;
  private Table table;

  @Test
  public void checkConstraint() {
    tableConstraint(table, "CK_PRICE_POSITIVE", TableConstraintType.check, "PRICE > 0");
    builder.build(table, tableNode);

    final Resource node =
        model.getResource("catalog://tables/PUBLIC.BOOKS/constraints/CK_PRICE_POSITIVE");
    assertThat(tableNode.hasProperty(sc(ShaclAnnotations.CHECK_CONSTRAINT), node), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("CK_PRICE_POSITIVE"));
    assertThat(node.getProperty(RDFS.label).getString(), is("CK_PRICE_POSITIVE"));
    assertThat(
        node.getProperty(sc(ShaclAnnotations.CHECK_DEFINITION)).getString(), is("PRICE > 0"));
    assertThat(
        node.getProperty(sc(ShaclAnnotations.FULL_NAME)).getString(),
        is("PUBLIC.BOOKS.CK_PRICE_POSITIVE"));
    // Nothing that SHACL validates is added
    assertThat(model.listStatements(null, SHACLM.sparql, (Resource) null).hasNext(), is(false));
    assertThat(model.listStatements(null, SHACLM.property, (Resource) null).hasNext(), is(false));
  }

  @Test
  public void checkConstraintWithoutADefinition() {
    tableConstraint(table, "CK_X", TableConstraintType.check, null);
    builder.build(table, tableNode);

    final Resource node = model.getResource("catalog://tables/PUBLIC.BOOKS/constraints/CK_X");
    assertThat(node.hasProperty(sc(ShaclAnnotations.CHECK_DEFINITION)), is(false));
    assertThat(node.hasProperty(SHACLM.name), is(true));
  }

  @Test
  @CaptureLogs
  public void namelessCheckConstraintIsNotWritten(final CapturedLogs logs) {
    tableConstraint(table, null, TableConstraintType.check, "PRICE > 0");
    builder.build(table, tableNode);

    assertThat(model.isEmpty(), is(true));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  public void otherConstraintsAreIgnored() {
    tableConstraint(table, "UQ_X", TableConstraintType.unique, null);
    builder.build(table, tableNode);
    assertThat(model.isEmpty(), is(true));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    builder = new ConstraintBuilder(model, new DirectMappingIris(BASE), new IdentifierAdapter());
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BOOKS);
  }

  @Test
  public void simpleTypeNameAndSchema() {
    tableConstraint(table, "CK_X", TableConstraintType.check, "PRICE > 0");
    trigger(table, "TRG_X");
    builder.build(table, tableNode);

    final Resource check = model.getResource("catalog://tables/PUBLIC.BOOKS/constraints/CK_X");
    final Resource trigger = model.getResource("catalog://tables/PUBLIC.BOOKS/triggers/TRG_X");
    assertThat(
        check.getProperty(sc(ShaclAnnotations.SIMPLE_TYPE_NAME)).getString(),
        is("table_constraint"));
    assertThat(
        trigger.getProperty(sc(ShaclAnnotations.SIMPLE_TYPE_NAME)).getString(), is("trigger"));
    assertThat(check.getProperty(sc(ShaclAnnotations.SCHEMA)).getString(), is("PUBLIC"));
    assertThat(check.getProperty(sc(ShaclAnnotations.PARENT)).getResource().getURI(), is(BOOKS));
    assertThat(trigger.getProperty(sc(ShaclAnnotations.PARENT)).getResource().getURI(), is(BOOKS));
    assertThat(trigger.getProperty(DCTerms.isPartOf).getResource().getURI(), is(BOOKS));
    // A CHECK constraint is not listed for isPartOf
    assertThat(check.hasProperty(DCTerms.isPartOf), is(false));
    assertThat(trigger.getProperty(sc(ShaclAnnotations.SCHEMA)).getString(), is("PUBLIC"));
  }

  @Test
  public void triggerNode() {
    final Trigger trigger = trigger(table, "TRG_AUDIT");
    when(trigger.getEventManipulationTypes()).thenReturn(Set.of(EventManipulationType.insert));
    when(trigger.getConditionTiming()).thenReturn(ConditionTimingType.before);
    builder.build(table, tableNode);

    final Resource node = model.getResource("catalog://tables/PUBLIC.BOOKS/triggers/TRG_AUDIT");
    assertThat(tableNode.hasProperty(sc(ShaclAnnotations.TRIGGER), node), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("TRG_AUDIT"));
    assertThat(node.getProperty(RDFS.label).getString(), is("TRG_AUDIT"));
    assertThat(
        node.getProperty(sc(ShaclAnnotations.TRIGGER_EVENT)).getString(),
        is(EventManipulationType.insert.toString()));
    assertThat(
        node.getProperty(sc(ShaclAnnotations.TRIGGER_TIMING)).getString(),
        is(ConditionTimingType.before.toString()));
  }

  @Test
  public void triggerWithoutEventAndTiming() {
    trigger(table, "TRG_PLAIN");
    builder.build(table, tableNode);

    final Resource node = model.getResource("catalog://tables/PUBLIC.BOOKS/triggers/TRG_PLAIN");
    assertThat(node.hasProperty(SHACLM.name), is(true));
    assertThat(node.hasProperty(sc(ShaclAnnotations.TRIGGER_EVENT)), is(false));
    assertThat(node.hasProperty(sc(ShaclAnnotations.TRIGGER_TIMING)), is(false));
  }

  private Property sc(final String term) {
    return model.createProperty(term);
  }
}
