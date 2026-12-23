# Architecture

## Modules

| Module | Purpose |
|--------|---------|
| `schemacrawler-text` | Text, Markdown and HTML output |
| `schemacrawler-diagram` | ER diagrams through Graphviz `dot` |
| `schemacrawler-operations` | Data operations such as count and quickdump |
| `schemacrawler-scripting` | JSR-223 scripting and templates (Velocity, Thymeleaf, FreeMarker, Mustache, Mermaid, DBML, PlantUML) |
| `schemacrawler-scribe` | Google OKF Markdown documentation output |
| `schemacrawler-semantic` | Semantic model of a schema, written as RDF |
| `schemacrawler-importance` | Table importance, and the `schemacrawler.vocabulary` package |
| `schemacrawler-commandline` | CLI entry point (picocli) and interactive shell (JLine) |
| `schemacrawler-lint` | Schema lint rules engine |
| `schemacrawler-docs` | Documentation |
| `schemacrawler-db2`, `-hsqldb`, `-mysql`, `-oracle`, `-postgresql`, `-sqlite`, `-sqlserver` | Bundled database connectors |
| `schemacrawler-dbconnectors` | YAML-defined database connectors |
| `schemacrawler-library-bom` | Bill of Materials |
| `schemacrawler-distrib` | ZIP distribution, built with `-Ddistrib` |
| `schemacrawler-verify`, `schemacrawler-verify-module` | ArchUnit, Docker image and module verification |

## Command Line

- Entry point: `schemacrawler.Main`.
- Command discovery: `CommandRegistry` loads `SchemaCrawlerCommandProvider` instances through `ServiceLoader`.
- Flow: `Main` → `LogCommand` → connection test or interactive shell detection → `SchemaCrawlerCommandLine`.
- Configuration: Typesafe Config reads `schemacrawler.config.properties`.

## Extension Points

| Interface | Registers |
|-----------|-----------|
| `schemacrawler.tools.executable.SchemaCrawlerCommandProvider` | CLI commands |
| `schemacrawler.tools.lint.LinterProvider` | Lint rules |
| `schemacrawler.tools.databaseconnector.DatabaseConnector` | Database plugins |

Register an implementation by adding its fully qualified class name to `src/main/resources/META-INF/services/<interface name>`.

## Database Plugins

Each bundled connector, such as `schemacrawler-postgresql`, has:

- `{Db}DatabaseConnector extends DatabaseConnector`: JDBC URL template, default port, CLI option declarations and optional metadata retrieval overrides.
- A one-line service file in `META-INF/services/`.
- An optional `{db}.information_schema/` resource folder of `.sql` files that override how views, routines, triggers, sequences and so on are queried.

Use `withSchemaRetrievalOptionsBuilder()` on `DatabaseConnectorOptionsBuilder` to suppress or replace a JDBC metadata retrieval strategy.

## Lint Rules

Each rule is a `BaseLinterProvider` subclass, registered through `ServiceLoader`, and a `BaseLinter` subclass that analyzes the schema. The optional linter configuration file is passed with `--linter-configs`.

## ArchUnit Rules

Enforced by `ArchitectureTest` in `schemacrawler-verify`, run with `-Dverify`.

- `lookup*()` methods return `Optional<T>`, never `null` or a bare type.
- No `System.out` or `System.err` in production code.
- Never throw `RuntimeException`, `Exception` or `Throwable`; use the SchemaCrawler exception hierarchy.
- `@ModelImplementation` classes are package-private, confined to `schemacrawler.crawl`, `schemacrawler.ermodel.implementation` or `schemacrawler.loader.catalog.model`. Code outside those packages must not reference them.
- `@Retriever` classes are package-private and confined to `schemacrawler.crawl`.
- Every `Mutable*` class carries `@ModelImplementation`.
- `Class.forName` is allowed only in `BasePluginCommandRegistry`.
- No package cycles across `schemacrawler.(**).*` slices.
- No `setAccessible()` calls.
