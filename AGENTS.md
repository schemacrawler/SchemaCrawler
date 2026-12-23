# AGENTS.md — SchemaCrawler

The command-line tool, text and diagram output, linting, scripting and database connectors, built on [SchemaCrawler-Core](https://github.com/schemacrawler/SchemaCrawler-Core).

## Build

Run `mvn clean verify`. SchemaCrawler-Core must be built first or resolved from Maven Central.

## Working Rules

- State assumptions. If the request is unclear or has several readings, ask. Say so if there is a simpler approach.
- Write the minimum code that solves the problem: no unrequested features, abstractions, configurability or handling of impossible cases.
- Change only what the request needs, in the existing style. Remove what your change orphans; mention other dead code without deleting it.
- Define how you will check success (usually a test), state a brief plan for multi-step work, and verify before finishing.

## Always

- Never use `var`; declare the actual Java type.
- Import classes instead of using fully qualified names, unless two names clash in the file.
- Format Java with Google Java style.
- In Markdown, keep each paragraph on a single line.

## More

- [Build and test](.agents/docs/build.md): flags, Graphviz, manifest metadata, versions
- [Architecture](.agents/docs/architecture.md): modules, CLI, extension points, ArchUnit rules
- [Java style](.agents/docs/java-style.md): code conventions
- [Testing](.agents/docs/testing.md): frameworks
