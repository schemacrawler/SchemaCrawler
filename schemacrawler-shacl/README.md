# SchemaCrawler SHACL

This module generates a SHACL shapes graph from SchemaCrawler catalog metadata, using Apache Jena 6.

## Build and runtime Java versions

SchemaCrawler builds on JDK 21 or later (JDK 25 in CI), because Apache Jena 6 class files need JDK 21 or later to compile. All modules, including this one, are still compiled with `--release 17`, so every published jar contains Java 17 bytecode. A build on JDK 17 fails with a clear message from the Maven enforcer.

At runtime, every SchemaCrawler command except `shacl` runs on Java 17 or later. The `shacl` command needs Java 21 or later. Java 25 is the supported runtime.

Tests in this module load Jena, so each test class carries the `@EnabledOnJava21` annotation and is skipped on a Java 17 test runtime.

## IRIs

The shapes graph uses two families of IRIs.

**Direct Mapping IRIs** identify the nodes that appear in RDF data. They follow the W3C Direct Mapping, with the schema added as a segment of the base IRI. The base IRI is set with `--base-iri` and defaults to `https://example.org/db/`; a trailing slash is added when it is missing. The schema segment is `<catalog>/<schema>` when the schema has both, the one that exists when it has only one, and `_` when it has neither; the names are used as they are, never in the quoted form of a full name. Names are percent-encoded as the R2RML IRI-safe form: only letters, digits, `-`, `.`, `_`, `~` and non-ASCII letters are kept.

| Node | IRI |
|---|---|
| Header (database) | `https://example.org/db/` |
| Schema | `https://example.org/db/PUBLIC/` |
| Table or view, and the class of each row | `https://example.org/db/PUBLIC/BOOKS` |
| Column, and the predicate of each value | `https://example.org/db/PUBLIC/BOOKS#TITLE` |
| Foreign key, and the predicate of each link | `https://example.org/db/PUBLIC/ORDER_LINES#ref-ORDER_ID;LINE_NO` |

**SchemaCrawler identifiers** (the `catalog://` URIs of SchemaCrawler Core, unchanged) identify the nodes that only describe the schema: primary keys, unique constraints, unique indexes, CHECK constraints, triggers and key columns, for example `catalog://tables/PUBLIC.BOOKS/constraints/PK_BOOKS` and `catalog://tables/PUBLIC.ORDER_LINES/constraints/FK_LINES_ORDERS/1`.

Each table, view, column, named foreign key and named schema also carries `sc:identifier`, whose object is its SchemaCrawler identifier (for example `catalog://tables/PUBLIC.BOOKS`), and every node that represents a database object carries its full name as `sc:fullName`. Dependent objects also carry `sc:parent`, the Direct Mapping IRI of their table, and `sc:parentIdentifier`, its SchemaCrawler identifier. It also carries `sc:name`, `sc:simpleTypeName` (for example `table`, `view`, `column`, `table_constraint`, `index`, `table_reference` or `trigger`) and `sc:schema`, the full name of its schema. Nodes are written in the order they were created, where the output format allows it.

## Contract for data

RDF data produced by a W3C Direct Mapping of one schema, with the base IRI followed by the schema segment and `/` as its base IRI (for example `https://example.org/db/PUBLIC/`), uses the same IRIs as the shapes: the table IRI as the class of each row, the column IRI as the predicate of each value, and the foreign key IRI as the predicate of each link. The shapes then apply to that data without alignment. This is a statement about the W3C standard; it has not been verified for any particular tool.

Two foreign keys of one table over the same columns share one predicate in the Direct Mapping, so they share one link property shape in the shapes graph, and a warning is logged.

## Annotation vocabulary

Annotations that have no standard SHACL, RDFS, Dublin Core or DCAT term use the namespace `https://www.schemacrawler.com/ns/shacl#` (prefix `sc`), defined in `ShaclAnnotations`. JDBC types are mapped to XSD datatypes by `XsdType`; types without a mapping fall back to `xsd:string`.
