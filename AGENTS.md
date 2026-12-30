# AGENTS.md — SchemaCrawler

The command-line tool, text and diagram output, linting, scripting and database connectors, built on [SchemaCrawler-Core](https://github.com/schemacrawler/SchemaCrawler-Core).

## Build

Run `mvn clean verify`. SchemaCrawler-Core must be built first or resolved from Maven Central.

## Graphify

Use Graphify first for every question about code: where it is, how it fits together, what depends on it and what a change affects. Run `graphify query "<question>"`, `graphify path "<A>" "<B>"`, `graphify explain "<concept>"` or `graphify affected "<symbol>"` before searching or reading source files. For another repository, add `--graph ../<repository>/graphify-out/graph.json`.

Read source files to modify or debug code, or when the graph lacks the detail. If the graph is missing or stale, and after changing code, run `graphify update .`.

## OpenSpec

Specs and changes for all SchemaCrawler repositories live in the `schemacrawler-plans` store, in `../SchemaCrawler-Notes`. Never create specs or changes anywhere else.

Use OpenSpec wherever possible: before writing code for a feature, behaviour change or non-trivial fix, check `openspec list --store schemacrawler-plans` and `openspec list --specs --store schemacrawler-plans`, then work through the `openspec-*` skills (explore, propose, apply, verify, sync, archive). Pass `--store schemacrawler-plans` to every `openspec` command that accepts it. Mechanical edits, such as typos and version bumps, need no change.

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
