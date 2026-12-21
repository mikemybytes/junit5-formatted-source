# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

Building requires JDK 17+ (CI uses 21). There is no separate lint step.

```bash
# Full build with all tests (same as CI)
./mvnw clean verify

# Single unit test class / method (library module)
./mvnw test -pl junit5-formatted-source -Dtest=IndexedArgumentPlaceholdersFormatAnalyzerTest
./mvnw test -pl junit5-formatted-source -Dtest='IndexedArgumentPlaceholdersFormatAnalyzerTest#methodName'

# Single integration test class. -am builds the library from the current sources, and the
# surefire flag stops the library module failing because it has no matching test.
./mvnw verify -pl junit5-formatted-source-tests -am \
  -Dtest=FormattedSourceTestIndexedPlaceholdersTest -Dsurefire.failIfNoSpecifiedTests=false
```

`bin/set-version.sh <version>` changes the version in all POMs. `bin/release.sh` performs a real release: it commits, tags, pushes to `main` and publishes to Maven Central and GitHub.

## Modules

- `junit5-formatted-source`: the published library. Compiled with `release 11`, so no newer language features or APIs (records, text blocks, `Stream.toList()`), including in its unit tests. These cover the format analyzers only.
- `junit5-formatted-source-tests`: integration tests that use the annotations as a library consumer would, from a separate JPMS module. Compiled for Java 17, so text blocks are fine here. It has `pom` packaging, with the compiler and surefire test goals bound explicitly.

## Architecture

The public API is two annotations, `@FormattedSource` (a plain argument source to combine with `@ParameterizedTest`) and `@FormattedSourceTest` (which includes `@ParameterizedTest` and names test cases automatically). Everything else is package-private. Each annotation has its own `ArgumentsProvider`, and both run the same pipeline:

1. `FormattedSourceData.from(annotation)` normalizes either annotation into a common value object.
2. `FormatAnalyzers.from(data)` picks a `FormatAnalyzer`: indexed (`{0}`, `{1}`; the default) or positional (when `argumentPlaceholder` is set).
3. The analyzer validates the format against the method's parameter count and produces a `FormatSpecification`: a regex built by `LinePatternFactory`, with one named group per argument (`a0`, `a1`, ...), plus the argument order.
4. `ArgumentsExtractor` matches each line against that regex and post-processes the values: strip whitespace, unquoted empty to `null`, unquote, `nullValues`, `emptyValue`. The order of these steps matters.
5. `RawArgumentsProcessor` is the only difference between the two providers: `passThrough()` for `@FormattedSource`, `testCaseName()` for `@FormattedSourceTest`. The latter wraps the first argument in JUnit's `Named` with the whole input line, which `@ParameterizedTest(name = "{0}")` then displays.

Values stay strings throughout; type conversion is left to JUnit's implicit argument conversion.

## Constraints

- The two annotations must keep identical attributes. Adding or changing one means updating both annotations (with Javadoc), both `FormattedSourceData.from` overloads, the integration tests and `docs/user-guide.md`.
- Integration tests come in four parallel classes: each annotation × indexed/positional placeholders. Cover new behaviour in all that apply.
- `junit.jupiter.version` is deliberately pinned to 5.8.0, the oldest supported version (Dependabot ignores it). Don't bump it or use newer JUnit APIs.
- JUnit is the library's only dependency; don't add others.
- There is intentionally no escaping for braces in the format string or for quote characters. The alternatives are `argumentPlaceholder` and `quoteCharacter`.
- Commit messages follow Conventional Commits (`fix:`, `docs:`, `chore:`, `build:`, ...); JReleaser generates the release changelog from them.
