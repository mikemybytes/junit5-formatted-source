# AGENTS.md

This file provides guidance to contributors and AI coding agents working with code in this repository.

## Before opening a pull request

- Run the full build with `./mvnw clean verify` and make sure it passes. CI runs the same build, including the checks of the project conventions.
- Update every part of this file that your change makes outdated, in the same pull request. Do the same for `README.md` and `docs/user-guide.md` when the change affects users.

## Design principles

- **Familiar to JUnit users.** This library is an extension of JUnit, and should feel as close as possible to its standard annotations. When in doubt about naming, defaults or behaviour, do what JUnit's `@CsvSource` does.
- **No external dependencies.** JUnit is the only dependency the library may have; don't add others to the `junit5-formatted-source` module (the build rejects them, whatever their scope). Test-only libraries such as AssertJ belong in `junit5-formatted-source-tests`.
- **Readability first.** Test cases should read like a specification. The input line doubles as the test case name.
- **Support the oldest practical versions.** Java 11 and JUnit 5.8.0 are compatibility promises to users, not leftovers. `junit.jupiter.version` is deliberately pinned to the oldest supported version (Dependabot ignores it): don't bump it or use newer JUnit APIs.
- **Small public API.** Only the two annotations are public. Keep new classes package-private.
- **Leave type conversion to JUnit.** The library only extracts strings; JUnit's implicit argument conversion does the rest.
- **Fail on invalid input.** Invalid formats and lines that don't match the format must throw, never be skipped silently.
- **Semantic versioning.** Releases follow it, so consider whether a change is breaking for users.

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

`bin/set-version.sh <version>` changes the version in all POMs. `bin/release.sh` performs a real release: it commits, tags, pushes to `main` and publishes to Maven Central and GitHub. It was last used in 2024 and probably no longer works as is.

## Modules

- `junit5-formatted-source`: the published library. Compiled with `release 11`, so no newer language features or APIs (records, text blocks, `Stream.toList()`), including in its unit tests. These cover internals that are easier to test directly than through the annotations, and use JUnit assertions (AssertJ is available only in the other module).
- `junit5-formatted-source-tests`: integration tests that use the annotations as a library consumer would, from a separate JPMS module. Also holds `ProjectConventionsTest`, which checks the project conventions. Compiled for Java 17, so text blocks are fine here. It has `pom` packaging, with the compiler and surefire test goals bound explicitly.

## Architecture

The public API is two annotations, `@FormattedSource` (a plain argument source to combine with `@ParameterizedTest`) and `@FormattedSourceTest` (which includes `@ParameterizedTest` and names test cases automatically). Each annotation has its own `ArgumentsProvider`, and both run the same pipeline:

1. `FormattedSourceData.from(annotation)` normalizes either annotation into a common value object.
2. `FormatAnalyzers.from(data)` picks a `FormatAnalyzer`: indexed (`{0}`, `{1}`; the default) or positional (when `argumentPlaceholder` is set).
3. The analyzer validates the format against the method's parameter count and turns it into a regex with one named group per argument.
4. `ArgumentsExtractor` hides the contents of whole quoted arguments when matching the line against that regex. It uses the original line for the values, then strips whitespace, converts unquoted empty values to `null`, removes quotes and applies `nullValues` and `emptyValue` in that order.
5. `RawArgumentsProcessor` is the only difference between the two providers: `passThrough()` for `@FormattedSource`, `testCaseName()` for `@FormattedSourceTest`. The latter wraps the first argument in JUnit's `Named` with the whole input line, which `@ParameterizedTest(name = "{0}")` then displays.

Behaviour that is easy to miss:

- With indexed placeholders, a format with n arguments must use each of `{0}` to `{n-1}` exactly once, in any order. Gaps and repeats are rejected.
- A test method may have more parameters than the format has arguments, so that JUnit can inject extras such as `TestInfo`.
- Keep the single-line semantics of `.*`. Protect separators inside whole quoted values and retain greedy matching for any extra separators outside them.
- `nullValues` applies to quoted values too.
- Quotes are removed only if they are the first and last characters of the value. With `ignoreLeadingAndTrailingWhitespace = false`, whitespace around a quoted value therefore keeps its quotes in place.

## Conventions

`ProjectConventionsTest` (in `junit5-formatted-source-tests`) enforces some of these conventions, and its failure messages explain the reasons. A passing build doesn't mean that all of them are followed. When a convention changes, update the test and this file together. Never weaken a rule just to make the build pass.

- The two annotations must keep identical attributes. Adding or changing one means updating both annotations (with Javadoc), both `FormattedSourceData.from` overloads, the integration tests and `docs/user-guide.md`.
- New attributes need a default that preserves existing behaviour, stated in the Javadoc.
- JPMS support is part of the product. Keep the module name `com.mikemybytes.junit5.formatted` stable, and update `module-info.java` when packages change.
- Use `Preconditions.require` with a message for user errors (`IllegalArgumentException`), and without one for internal checks (`IllegalStateException`).
- Integration tests come in four parallel classes: each annotation × indexed/positional placeholders. Cover new behaviour in all that apply.
- Test names state how the system works, not how it should work, so they never start with `should`: `supportsEmptyValues`, not `shouldSupportEmptyValues`.
- Quote characters intentionally can't be escaped; users pick another `quoteCharacter` instead. Braces in the format string can't currently be escaped either; the alternative is `argumentPlaceholder`.
- Commit messages follow Conventional Commits (`fix:`, `docs:`, `chore:`, `build:`, ...); JReleaser generates the release changelog from them. If there is a related issue, put its number after the type: `feat: #25 Support positional argument placeholders`.
