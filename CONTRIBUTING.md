# Contributing

Thanks for your interest in JUnit 5 FormattedSource! Bug reports, ideas and pull requests are all welcome.

## Before you start

- **Found a bug?** Open an issue with the annotation you used, the input, and what you expected to happen.
- **Planning a new feature or a bigger change?** Please open an issue first, so that we can agree on
  the direction before you spend time on it.
- **Fixing something small?** Feel free to go straight to a pull request.

## Making changes

You need JDK 17+. Maven is included via the wrapper.

[AGENTS.md](AGENTS.md) describes the design principles, architecture and conventions of the project.
Despite its name, it's meant for humans too. The most important points:

- JUnit is the only dependency of the library.
- The library has to work with Java 11+ and JUnit 5.8.0+.
- When adding new behaviour, look at JUnit's `@CsvSource` first. The library should feel familiar to its users,
  so similar features should have similar names, defaults and behaviour.
- `@FormattedSource` and `@FormattedSourceTest` always have the same attributes.
- New behaviour comes with tests, and with documentation if it affects users.

## Opening a pull request

1. Run the full build and make sure it passes:

   ```bash
   ./mvnw clean verify
   ```

   It also checks some of the project conventions. If one of them is broken, the error message explains
   what is expected and why.
2. Update the documentation that your change makes outdated.
3. Follow [Conventional Commits](https://www.conventionalcommits.org/) in the pull request title,
   with the issue number if there is one: `fix: #107 Ignore blank lines in textBlock`.
