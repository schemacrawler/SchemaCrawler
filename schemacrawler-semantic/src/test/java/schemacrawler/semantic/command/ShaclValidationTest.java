/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.semantic.command;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static schemacrawler.semantic.SemanticTestUtility.graph;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.io.StringReader;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import org.apache.jena.graph.Graph;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.shacl.ShaclValidator;
import org.apache.jena.shacl.Shapes;
import org.apache.jena.shacl.ValidationReport;
import org.apache.jena.shacl.validation.ReportEntry;
import org.apache.jena.shacl.vocabulary.SHACLM;
import org.apache.jena.sparql.path.P_Link;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import schemacrawler.semantic.EnabledOnJava21;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

/**
 * Validates hand-written RDF, in the form that the W3C Direct Mapping produces, against the shapes
 * generated for the test database. The data uses the table IRI as the class of each row, the column
 * IRI as the predicate of each value, and the reference property IRI as the predicate of each link,
 * and a NULL gives no triple.
 */
@EnabledOnJava21
@WithTestDatabase
public class ShaclValidationTest {

  private static final String BASE = "https://example.org/db/";
  private static final String SALES_SCHEMA = BASE + "PUBLIC/PUBLISHER%20SALES/";

  private static final String PREFIXES =
      """
      @prefix xsd: <http://www.w3.org/2001/XMLSchema#> .
      @prefix reg: <%sREGIONS> .
      """
          .formatted(SALES_SCHEMA);

  /** Two regions and one sale that links to the first region by the composite key. */
  private static final String CONFORMING =
      """
      <%1$sREGIONS/POSTALCODE=02134;COUNTRY=US> a <%1$sREGIONS> ;
          <%1$sREGIONS#CITY> "Boston" ;
          <%1$sREGIONS#POSTALCODE> "02134" ;
          <%1$sREGIONS#STATE> "MA" ;
          <%1$sREGIONS#COUNTRY> "US" .
      <%1$sREGIONS/POSTALCODE=75001;COUNTRY=FR> a <%1$sREGIONS> ;
          <%1$sREGIONS#CITY> "Paris" ;
          <%1$sREGIONS#POSTALCODE> "75001" ;
          <%1$sREGIONS#STATE> "PA" ;
          <%1$sREGIONS#COUNTRY> "FR" .
      <%1$sSALES/1> a <%1$sSALES> ;
          <%1$sSALES#PERIODENDDATE> "2020-01-31"^^<http://www.w3.org/2001/XMLSchema#date> ;
          <%1$sSALES#TOTALAMOUNT> "12.5"^^<http://www.w3.org/2001/XMLSchema#double> ;
          <%1$sSALES#POSTALCODE> "02134" ;
          <%1$sSALES#COUNTRY> "US" ;
          <%1$sSALES#ref-POSTALCODE;COUNTRY> <%1$sREGIONS/POSTALCODE=02134;COUNTRY=US> .
      """
          .formatted(SALES_SCHEMA);

  private static Shapes shapes;

  @BeforeAll
  public static void generateShapes(final DatabaseConnectionSource connectionSource) {
    final Model model =
        graph(
            BASE,
            getCatalog(connectionSource.get(), schemaCrawlerOptionsWithMaximumSchemaInfoLevel));
    addAllowedValues(model, SALES_SCHEMA + "REGIONS#CITY", "Boston", "Paris", "Cambridge");
    addAllowedValues(model, SALES_SCHEMA + "SALES#SALESDATAID", "1", "2");
    shapes = Shapes.parse(model);
  }

  private static void addAllowedValues(
      final Model model, final String propertyPath, final String... values) {
    final Resource propertyShape =
        model.listResourcesWithProperty(SHACLM.path, model.createResource(propertyPath)).next();
    final RDFNode[] literals =
        Arrays.stream(values)
            .map(value -> (RDFNode) model.createLiteral(value))
            .toArray(RDFNode[]::new);
    propertyShape.addProperty(SHACLM.in, model.createList(literals));
  }

  /** Checks the column shape and predicate that the only violation of the data names. */
  private static void assertSalesColumnViolation(final String data, final String column) {
    final ReportEntry entry = validate(data).getEntries().iterator().next();
    assertThat(
        entry.source().getURI(),
        is("urn:dbcatalog:v0:*:column:PUBLIC/PUBLISHER%20SALES/" + column));
    assertThat(
        ((P_Link) entry.resultPath()).getNode().getURI(),
        is(SALES_SCHEMA + column.replace("/", "#")));
  }

  private static ValidationReport validate(final String turtle) {
    final Model data = ModelFactory.createDefaultModel();
    RDFDataMgr.read(data, new StringReader(turtle), BASE, Lang.TURTLE);
    final Graph graph = data.getGraph();
    return ShaclValidator.get().validate(shapes, graph);
  }

  private static Map<String, Integer> violations(final String turtle) {
    final ValidationReport report = validate(turtle);
    final Map<String, Integer> counts = new TreeMap<>();
    for (final ReportEntry entry : report.getEntries()) {
      final String component = entry.sourceConstraintComponent().getURI().replaceAll(".*#", "");
      counts.merge(component, 1, Integer::sum);
    }
    return counts;
  }

  @Test
  public void conformingDataHasNoViolations() {
    assertThat(violations(CONFORMING), is(Map.of()));
  }

  @Test
  public void enumValueViolation() {
    final String data = CONFORMING.replace("\"Boston\"", "\"London\"");
    assertThat(violations(data), is(Map.of("InConstraintComponent", 1)));
    assertSalesColumnViolation(data, "REGIONS/CITY");
  }

  @Test
  public void datatypeViolation() {
    final String data =
        CONFORMING.replace(
            "\"12.5\"^^<http://www.w3.org/2001/XMLSchema#double>",
            "\"12.5\"^^<http://www.w3.org/2001/XMLSchema#string>");
    assertThat(violations(data), is(Map.of("DatatypeConstraintComponent", 1)));
    assertSalesColumnViolation(data, "SALES/TOTALAMOUNT");
  }

  @Test
  public void foreignKeyClassViolation() {
    // The link points to a node that is not a REGIONS row
    final String data =
        CONFORMING.replace(
            "#ref-POSTALCODE;COUNTRY> <%1$sREGIONS/POSTALCODE=02134;COUNTRY=US>"
                .formatted(SALES_SCHEMA),
            "#ref-POSTALCODE;COUNTRY> <%1$sSALES/1>".formatted(SALES_SCHEMA));
    assertThat(data.equals(CONFORMING), is(false));
    assertThat(violations(data), is(Map.of("ClassConstraintComponent", 1)));
    final ReportEntry entry = validate(data).getEntries().iterator().next();
    assertThat(
        entry.source().getURI(),
        startsWith("urn:dbcatalog:v0:*:foreign_key:PUBLIC/PUBLISHER%20SALES/SALES/"));
    assertThat(
        ((P_Link) entry.resultPath()).getNode().getURI(),
        is(SALES_SCHEMA + "SALES#ref-POSTALCODE;COUNTRY"));
  }

  @Test
  public void maxLengthViolation() {
    final String data = CONFORMING.replace("\"MA\"", "\"MAS\"");
    assertThat(violations(data), is(Map.of("MaxLengthConstraintComponent", 1)));
    assertSalesColumnViolation(data, "REGIONS/STATE");
  }

  @Test
  public void notNullViolation() {
    final String data = CONFORMING.replaceAll("(?m)^.*SALES#POSTALCODE> \"02134\" ;\n", "");
    assertThat(data.equals(CONFORMING), is(false));
    assertThat(violations(data), is(Map.of("MinCountConstraintComponent", 1)));
    assertSalesColumnViolation(data, "SALES/POSTALCODE");
  }

  @Test
  public void missingNullableEnumValueIsAllowed() {
    // The sale has no SALESDATAID, BOOKID and COUPON_ID triples, since those are
    // NULL
    assertThat(CONFORMING.contains("SALESDATAID"), is(false));
    assertThat(violations(CONFORMING), is(Map.of()));
  }

  @Test
  public void uniquenessViolationIsReportedForBothRows() {
    final String data =
        CONFORMING
            + """
            <%1$sREGIONS/duplicate> a <%1$sREGIONS> ;
                <%1$sREGIONS#CITY> "Cambridge" ;
                <%1$sREGIONS#POSTALCODE> "02134" ;
                <%1$sREGIONS#STATE> "MA" ;
                <%1$sREGIONS#COUNTRY> "US" .
            """
                .formatted(SALES_SCHEMA);
    assertThat(violations(data), is(Map.of("SPARQLConstraintComponent", 2)));
  }
}
