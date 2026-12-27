/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.generate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static schemacrawler.semantic.generate.MockMetadata.BASE;
import static schemacrawler.semantic.generate.MockMetadata.model;
import static schemacrawler.semantic.generate.MockMetadata.table;
import static schemacrawler.semantic.generate.MockMetadata.tableConstraint;
import static schemacrawler.semantic.generate.MockMetadata.trigger;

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
import schemacrawler.schema.Catalog;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.ConditionTimingType;
import schemacrawler.schema.EventManipulationType;
import schemacrawler.schema.TableConstraintType;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.semantic.annotations.CheckConstraintAnnotation;
import schemacrawler.semantic.annotations.ObjectAnnotation;
import schemacrawler.semantic.annotations.SemanticAnnotation;
import schemacrawler.semantic.annotations.TableAnnotation;
import schemacrawler.semantic.annotations.TriggerAnnotation;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.test.utility.crawl.LightTrigger;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;

@EnabledOnJava21
public class ConstraintContributorTest {

  private static final String BOOKS = BASE + "PUBLIC/BOOKS";

  private Model model;
  private ConstraintContributor contributor;
  private Resource tableNode;
  private LightTable table;

  @Test
  public void checkConstraint() {
    tableConstraint(table, "CK_PRICE_POSITIVE", TableConstraintType.check, "PRICE > 0");
    contributor.contribute(table, tableNode);

    final Resource node =
        model.getResource("urn:dbcatalog:v0:*:check_constraint:*/PUBLIC/BOOKS/CK_PRICE_POSITIVE");
    assertThat(tableNode.hasProperty(sc(TableAnnotation.checkConstraint), node), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("CK_PRICE_POSITIVE"));
    assertThat(node.getProperty(RDFS.label).getString(), is("CK_PRICE_POSITIVE"));
    assertThat(
        node.getProperty(sc(CheckConstraintAnnotation.checkDefinition)).getString(),
        is("PRICE > 0"));
    assertThat(
        node.getProperty(sc(ObjectAnnotation.fullName)).getString(),
        is("PUBLIC.BOOKS.CK_PRICE_POSITIVE"));
    // Nothing that SHACL validates is added
    assertThat(model.listStatements(null, SHACLM.sparql, (Resource) null).hasNext(), is(false));
    assertThat(model.listStatements(null, SHACLM.property, (Resource) null).hasNext(), is(false));
  }

  @Test
  public void checkConstraintWithoutADefinition() {
    tableConstraint(table, "CK_X", TableConstraintType.check, null);
    contributor.contribute(table, tableNode);

    final Resource node =
        model.getResource("urn:dbcatalog:v0:*:check_constraint:*/PUBLIC/BOOKS/CK_X");
    assertThat(node.hasProperty(sc(CheckConstraintAnnotation.checkDefinition)), is(false));
    assertThat(node.hasProperty(SHACLM.name), is(true));
  }

  @Test
  @CaptureLogs
  public void namelessCheckConstraintIsNotWritten(final CapturedLogs logs) {
    tableConstraint(table, null, TableConstraintType.check, "PRICE > 0");
    contributor.contribute(table, tableNode);

    assertThat(model.isEmpty(), is(true));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  @CaptureLogs
  public void systemGeneratedCheckConstraintIsNotWritten(final CapturedLogs logs) {
    tableConstraint(table, "SYS_C008753", TableConstraintType.check, "PRICE > 0");
    contributor.contribute(table, tableNode);

    assertThat(model.isEmpty(), is(true));
    assertThat(logs.contains(Level.WARNING, "PUBLIC.BOOKS"), is(true));
  }

  @Test
  public void objectTypeAndSchema() {
    tableConstraint(table, "CK_X", TableConstraintType.check, "PRICE > 0");
    trigger(table, "TRG_X");
    contributor.contribute(table, tableNode);

    final Resource check =
        model.getResource("urn:dbcatalog:v0:*:check_constraint:*/PUBLIC/BOOKS/CK_X");
    final Resource trigger = model.getResource("urn:dbcatalog:v0:*:trigger:*/PUBLIC/BOOKS/TRG_X");
    assertThat(
        check.getProperty(sc(ObjectAnnotation.objectType)).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.check_constraint)));
    assertThat(
        trigger.getProperty(sc(ObjectAnnotation.objectType)).getResource().getURI(),
        is(FacetIris.iri(ConceptualObjectType.trigger)));
    assertThat(check.getProperty(sc(ObjectAnnotation.schema)).getString(), is("PUBLIC"));
    assertThat(check.getProperty(sc(ObjectAnnotation.parent)).getResource().getURI(), is(BOOKS));
    assertThat(trigger.getProperty(sc(ObjectAnnotation.parent)).getResource().getURI(), is(BOOKS));
    assertThat(trigger.getProperty(DCTerms.isPartOf).getResource().getURI(), is(BOOKS));
    // A CHECK constraint is not listed for isPartOf
    assertThat(check.hasProperty(DCTerms.isPartOf), is(false));
    assertThat(trigger.getProperty(sc(ObjectAnnotation.schema)).getString(), is("PUBLIC"));
  }

  @Test
  public void otherConstraintsAreIgnored() {
    tableConstraint(table, "UQ_X", TableConstraintType.unique, null);
    contributor.contribute(table, tableNode);
    assertThat(model.isEmpty(), is(true));
  }

  @BeforeEach
  public void setUp() {
    model = model();
    contributor =
        new ConstraintContributor(
            new ShapeContext(
                mock(Catalog.class),
                model,
                new DirectMappingIris(BASE),
                new ShaclShapeIris(BASE),
                new IdentifierIris()));
    table = table("PUBLIC", "BOOKS");
    tableNode = model.createResource(BOOKS);
  }

  @Test
  public void triggerNode() {
    final LightTrigger trigger = trigger(table, "TRG_AUDIT");
    trigger.setEventManipulationTypes(Set.of(EventManipulationType.insert));
    trigger.setConditionTiming(ConditionTimingType.before);
    contributor.contribute(table, tableNode);

    final Resource node = model.getResource("urn:dbcatalog:v0:*:trigger:*/PUBLIC/BOOKS/TRG_AUDIT");
    assertThat(tableNode.hasProperty(sc(TableAnnotation.trigger), node), is(true));
    assertThat(node.getProperty(SHACLM.name).getString(), is("TRG_AUDIT"));
    assertThat(node.getProperty(RDFS.label).getString(), is("TRG_AUDIT"));
    assertThat(
        node.getProperty(sc(TriggerAnnotation.triggerEvent)).getString(),
        is(EventManipulationType.insert.toString()));
    assertThat(
        node.getProperty(sc(TriggerAnnotation.triggerTiming)).getString(),
        is(ConditionTimingType.before.toString()));
  }

  @Test
  public void triggerWithoutEventAndTiming() {
    trigger(table, "TRG_PLAIN");
    contributor.contribute(table, tableNode);

    final Resource node = model.getResource("urn:dbcatalog:v0:*:trigger:*/PUBLIC/BOOKS/TRG_PLAIN");
    assertThat(node.hasProperty(SHACLM.name), is(true));
    assertThat(node.hasProperty(sc(TriggerAnnotation.triggerEvent)), is(false));
    assertThat(node.hasProperty(sc(TriggerAnnotation.triggerTiming)), is(false));
  }

  private Property sc(final SemanticAnnotation term) {
    return model.createProperty(FacetIris.iri(term));
  }
}
