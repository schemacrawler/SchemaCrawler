# Java Style

## General

- Format with Google Java style.
- Use `final` on fields, parameters and local variables.
- Sort methods by static or not, then by visibility, then alphabetically.
- Prefer streams over loops where the intent is clearer.
- Avoid mutable shared state.
- Add `@Serial` to `serialVersionUID`.
- Java files use CRLF and 2-space indents; `*.sh` files use LF.

## Immutability and Builders

- Mutable `Mutable*` implementations stay package-private; expose read-only interfaces.
- Options objects are immutable and built by `*Builder` classes, for example `LimitOptionsBuilder.builder()...toOptions()`. Add builder methods, never setters. The `Builder<T>` interface is `us.fatehi.utility.Builder`.
- Utility classes are `public final`, marked `@UtilityMarker`, with a private constructor that throws `UnsupportedOperationException`.

## Null Safety

- Return empty `Optional` or collections instead of `null`.
- Use `@Nullable` (from `us.fatehi.utility`) where `null` is accepted.
- Check mandatory constructor dependencies with `Objects.requireNonNull()`.
- Return `Collection` or `List` from APIs, not `Iterator`.

## Logging

Use `java.util.logging`, with `private static final Logger LOGGER = Logger.getLogger(MyClass.class.getName());`. Guard messages with a level check and use `us.fatehi.utility.string.StringFormat` for lazy formatting instead of concatenation.

## Exceptions

| Exception | Use |
|-----------|-----|
| `SchemaCrawlerException` | Abstract runtime base class |
| `DatabaseAccessException` | Wraps `SQLException` with context |
| `ExecutionRuntimeException` | Command failures visible to the user |
| `InternalRuntimeException` | Programming errors and unexpected internal state |
| `NotLoadedException` | Access to catalog data that was not loaded |

Never throw `RuntimeException`, `Exception` or `Throwable`. Catch `Exception` only in outermost loops; log and continue.

## Javadoc

- Write meaningful Javadoc for public API, starting with a concise sentence such as "Gets the column data types".
- Add `@param`, `@return` and `@throws` where they say something the signature does not.
- Package-private classes need only a brief class comment.

## In This Repository

- Declare dependency versions only in `schemacrawler-parent/pom.xml`.
