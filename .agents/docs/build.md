# Build and Test

```bash
mvn clean verify                  # build and unit tests
mvn clean verify -Dverify         # ArchUnit architecture tests
mvn clean verify -Dheavydb        # Testcontainers database tests (needs Docker)
mvn test -Dtest=VersionTest       # one test class
mvn test -Dtest=VersionTest#version
```

```bash
mvn clean verify -Ddistrib        # distribution artifacts and examples
```

Diagram tests need Graphviz (`dot` on `PATH`) and are skipped silently without it. Set `-DSC_GRAPHVIZ_PROC_DISABLE=true` to skip them explicitly.

## Manifest Metadata

The `git-commit-id-maven-plugin` adds Git commit, commit time and branch to JAR manifests, along with implementation and specification attributes. The build fails without an accessible `.git/` directory; a detached HEAD is fine.

## Versions

SchemaCrawler shares its version with SchemaCrawler-Core, and same-product dependencies use `${project.version}`. Do not add version literals or embed versions in resource files. Declare dependency versions only in `schemacrawler-parent/pom.xml`, which lives in SchemaCrawler-Core.
