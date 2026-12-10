# SchemaCrawler SHACL

This module generates a SHACL shapes graph from SchemaCrawler catalog metadata, using Apache Jena 6.

## Build and runtime Java versions

SchemaCrawler builds on JDK 21 or later (JDK 25 in CI), because Apache Jena 6 class files need JDK 21 or later to compile. All modules, including this one, are still compiled with `--release 17`, so every published jar contains Java 17 bytecode. A build on JDK 17 fails with a clear message from the Maven enforcer.

At runtime, every SchemaCrawler command except `shacl` runs on Java 17 or later. The `shacl` command needs Java 21 or later. Java 25 is the supported runtime.

Tests in this module load Jena, so each test class carries the `@EnabledOnJava21` annotation and is skipped on a Java 17 test runtime.
