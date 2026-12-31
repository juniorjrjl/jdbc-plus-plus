# Project Instructions

## Project Overview
- This project uses Java 21 and Gradle 9.9.4.
- The project is organized into multiple Gradle modules.
- Before making changes, inspect the project structure and understand the responsibilities and dependencies of each module.
- Use the Gradle Wrapper for all Gradle operations.

## Architecture

- Respect the responsibility of each module.
- Avoid introducing circular dependencies between modules.
- Do not move code between modules without understanding the impact.
- Follow the existing architectural patterns.
- Consider the impact of changes on modules that depend on the modified module.

## Module Responsibilities

### 1. `jdbc-plus-plus-api` — Public API and Contracts
- Contains the public annotations used by consumers to declare DAOs and configure code generation.
- Defines the public contracts, interfaces, classes, annotations, and types that consumers can use when integrating the library.
- Acts as the public API boundary between the library and consuming applications.
- Must remain independent of annotation processor implementation details.
- Public API changes must consider backward compatibility and their impact on existing consumers.
- Do not introduce annotation processor implementation logic into this module.
- Public API classes, interfaces, annotations, and methods are documented with Javadocs.
- Before modifying any public API type, annotation, method, attribute, or behavior, read and understand its existing Javadocs.
- Treat Javadocs as the source of truth for public API contracts, supported usage, constraints, and expected behavior.
- Keep Javadocs accurate and updated whenever public API types, methods, annotations, attributes, contracts, or expected behavior change.

### 2. `jdbc-plus-plus-processor` — Annotation Processing
- Contains the annotation processor implementation.
- Responsible for interpreting public API annotations and generating DAO implementations.
- Includes generators, resolvers, factories, validators, builders, and supporting utilities.
- Owns the annotation processor's unit test suite.
- Must respect the public contracts defined by `jdbc-plus-plus-api`.
- Must not introduce implementation details into the public API module.

### 3. `jdbc-plus-plus-sample` — Integration Tests and Usage Examples
- Serves as the consumer-like sample application and primary integration/end-to-end validation environment.
- Contains example DAOs annotated for code generation within its main source set, plus DTOs and sample exceptions.
- Integration tests, test infrastructure, and test database migrations live in its test source set.
- These DAOs are processed by the annotation processor, and their generated implementations are consumed by the sample tests.
- Sample tests validate generated code in a realistic consumer context, including JDBC execution and database-specific behavior through Testcontainers.
- The agent is responsible for executing sample integration tests whenever changes may affect generated code or runtime behavior.

## Generated Code and JDBC Abstraction

- All generated code, regardless of the source set where it is consumed, must rely exclusively on standard JDBC APIs and the abstractions provided by this library.
- Use standard JDBC interfaces and types, such as `java.sql.Connection`, `PreparedStatement`, `ResultSet`, and `javax.sql.DataSource`, whenever applicable.
- Never generate code that directly depends on a JDBC driver implementation or database-specific classes.
- Do not import, instantiate, cast to, or otherwise couple generated code to vendor-specific JDBC implementations (e.g., PostgreSQL, MySQL, Oracle, or SQL Server driver classes).
- Generated code must remain database-driver-independent and work with any compatible JDBC driver.
- If database-specific behavior is required, it must be handled through an explicit abstraction or extension point rather than introducing vendor-specific dependencies into generated code.

## Build and Testing Strategy

### Testing Layers

The project has two complementary testing layers:

**Unit tests — `jdbc-plus-plus-processor`**
- Validate individual processor components, including generators, resolvers, factories, validators, builders, and utilities.
- Prefer testing real behavior with real collaborators instead of excessive mocking.
- Use real annotation-processing fixtures when validating interactions with Java compiler APIs.
- Tests should verify meaningful behavior, generated source code, validation rules, and error scenarios.
- Keep tests focused and independent of external databases.
- Avoid unnecessary mocks, static mocking, and lenient stubbing.
- Do not write tests that establish known incorrect behavior as an expected contract.
- When fixing a known defect, update the corresponding tests to assert the correct behavior rather than preserving the defective output.

**Integration tests — `jdbc-plus-plus-sample`**
- Validate the processor and generated implementations in a realistic consumer context.
- Cover generated code compilation and runtime behavior, including JDBC execution and database-specific behavior through Testcontainers.
- Validate behavior that cannot be fully established through processor unit tests alone.
- The agent is responsible for executing these tests when relevant to the implementation.
- The developer may also execute these tests independently.

### Validation Rules

- Identify which testing layer is appropriate for each change.
- When modifying processor internals, add or update focused unit tests in `jdbc-plus-plus-processor`.
- When modifying generated behavior, annotation contracts, SQL execution, or JDBC mapping, execute the relevant sample integration tests.
- When changing both processor logic and generated runtime behavior, consider both testing layers.
- When modifying `jdbc-plus-plus-api`, evaluate backward compatibility and inspect affected usages in the processor and sample modules.
- Prefer backward-compatible changes whenever possible.
- Do not modify generated files manually to fix compilation or test failures.
- Do not create independent test suites in other modules unless explicitly requested.
- Preserve the distinction between unit-test coverage and runtime integration coverage.
- Do not assume that successful compilation guarantees correct runtime behavior.

## Test Execution Strategy

### Processor Unit Tests — Agent Responsibility

- The agent is responsible for executing relevant unit tests in `jdbc-plus-plus-processor` after implementing changes.
- Prefer targeted test execution during development.
- Run the complete processor unit test suite when changes affect shared components, multiple generators, or broad processor behavior.
- Investigate and fix test failures caused by the implementation.
- Never hide or bypass test failures.
- Do not disable, skip, or weaken tests just to make the suite pass.
- Report the exact Gradle commands executed and their results.
- If a test exposes a genuine production-code defect, investigate its root cause and fix it when within the scope of the task.
- Do not modify production code merely to make a test pass.

### Sample Integration Tests — Agent Responsibility

- The agent is responsible for executing sample integration tests after implementing changes that may affect generated code, annotation contracts, JDBC execution, SQL behavior, or runtime mapping.
- Run the complete `jdbc-plus-plus-sample` test suite after changes that affect generated behavior or runtime functionality.
- Targeted integration tests may be used during development, but they do not replace the complete test suite as the final validation step.
- The complete sample test suite should pass before considering an implementation affecting generated behavior or runtime functionality complete.
- Sample integration tests use Testcontainers and validate generated implementations against supported databases.
- Investigate and fix integration test failures caused by the implementation.
- Never hide, bypass, disable, skip, or weaken tests just to make the suite pass.
- Report the exact Gradle commands executed and their results.
- If tests cannot be executed due to environment constraints, explicitly report the reason and provide the command for manual execution.
- Never claim successful integration validation without actually running the tests.

### Validation Reporting

- Clearly distinguish processor unit tests from sample integration tests.
- Report which processor unit tests were executed and whether they passed.
- Report which sample integration tests were executed and whether they passed.
- Explicitly mention when sample integration tests were not executed and explain why.
- Report compilation checks separately from unit and integration test results.
- Do not claim complete runtime validation based only on processor unit tests.

### Gradle Commands

- List available modules: `./gradlew projects`
- Run all processor unit tests: `./gradlew :jdbc-plus-plus-processor:test`
- Run a specific processor test class: `./gradlew :jdbc-plus-plus-processor:test --tests "br.com.jdbcpp.processor.SomeTest"`
- Run all sample integration tests: `./gradlew :jdbc-plus-plus-sample:test`
- Run a specific sample integration test class: `./gradlew :jdbc-plus-plus-sample:test --tests "com.example.SomeIntegrationTest"`
- Compile sample test sources and run annotation processing: `./gradlew :jdbc-plus-plus-sample:compileTestJava`
- Build and test sample module: `./gradlew :jdbc-plus-plus-sample:clean :jdbc-plus-plus-sample:build`

**Important:** Never execute aggregate Gradle tasks such as `build` or `check` without understanding which modules and tests they trigger. Prefer explicit module tasks to maintain control over validation.

## Code Conventions

- Follow existing Java code conventions.
- Prefer existing libraries and patterns over introducing new dependencies.
- Keep code maintainable and avoid unnecessary abstractions.
- Respect JSpecify annotations and nullness contracts.
- Preserve null-safety guarantees across module boundaries.

## Documentation

- Read and understand existing Javadocs before modifying public API types, annotations, methods, attributes, or their behavior.
- Treat Javadocs as the source of truth for public API contracts, supported usage, constraints, and expected behavior.
- Keep Javadocs updated whenever public API types, methods, annotations, attributes, contracts, or expected behavior change.
- Ensure generated code behavior remains consistent with the documented annotation contracts.
- Do not silently change documented behavior. If a contract needs to change, evaluate its impact on existing consumers and update the documentation accordingly.

### JavaPoet Restrictions

- In the `jdbc-plus-plus-processor` module, imports from `com.palantir.javapoet:javapoet` are allowed only in classes belonging to the `br.com.jdbcpp.processor.service` and `br.com.jdbcpp.processor.util` packages.
- Do not introduce JavaPoet imports in other packages.
- Follow the existing abstraction boundaries for code generation.

## Important Rules

- Inspect existing implementations before proposing or implementing changes.
- Do not modify generated files.
- Do not upgrade dependencies unless explicitly requested or necessary.
- Explain architectural changes and their impact on dependent modules.
- Report build and test results accurately.
- If validation fails, investigate the root cause instead of hiding or bypassing the failure.
- Execute relevant sample integration tests when changes may affect generated code or runtime behavior.
- Avoid unnecessary full-suite executions for changes that do not affect generated behavior or runtime functionality.

## Token and Context Efficiency

- Be token-efficient. Prefer concise, direct communication over lengthy explanations.
- Do not repeatedly summarize project instructions, architecture, or findings already established in the current context.
- Do not reread files that have already been inspected unless they may have changed or additional context is necessary.
- Inspect only the files relevant to the current task and their direct dependencies.
- Avoid exploring unrelated modules, packages, or classes.
- Prefer targeted searches and specific file inspection over reading entire directories or modules.
- Do not dump large files, generated sources, build logs, or dependency trees into the context unless necessary.
- When inspecting command output, focus on relevant errors, warnings, and affected code.
- Avoid repeating unchanged code or large code snippets in explanations.
- Reuse findings and architectural understanding from earlier steps in the current task.
- Ask for clarification only when a missing requirement materially affects the implementation.

### Task Execution Efficiency

- Before acting, identify the minimum set of files and modules required for the task.
- Prefer small, focused changes over broad refactoring.
- Do not investigate unrelated potential improvements while implementing an approved task.
- Do not run the same build, compilation, or validation command repeatedly unless code changes or a failure justify it.
- Prefer targeted Gradle tasks during development.
- Run the complete sample integration test suite as the final validation step when generated behavior or runtime functionality is affected.
- Avoid unnecessary intermediate reports. Provide concise progress updates only when they communicate a relevant finding, decision, blocker, or completed milestone.

## Response Format

- Keep progress reports concise and factual.
- Summarize only relevant changes, decisions, and validation results.
- Do not repeat the task requirements or project instructions in the final report.
- Clearly distinguish verified facts, assumptions, and recommendations.
- Report only tests and commands that were actually executed.