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

## Generated Code and JDBC Abstraction
- All generated code, regardless of the source set where it is consumed, must rely exclusively on standard JDBC APIs and the abstractions provided by this library.
- Use standard JDBC interfaces and types, such as `java.sql.Connection`, `PreparedStatement`, `ResultSet` and `javax.sql.DataSource`, whenever applicable.
- Never generate code that directly depends on a JDBC driver implementation or database-specific classes.
- Do not import, instantiate, cast to, or otherwise couple generated code to vendor-specific JDBC implementations (e.g., PostgreSQL, MySQL, Oracle or SQL Server driver classes).
- Generated code must remain database-driver-independent and work with any compatible JDBC driver.
- If database-specific behavior is required, it must be handled through an explicit abstraction or extension point rather than introducing vendor-specific dependencies into generated code.

## Build and Testing Strategy

### Important: Sample Module as the Integration and Validation Environment
- The `jdbc-plus-plus-sample` module is the primary integration and validation environment for the library.
- The DAOs annotated for code generation are located in the sample module, within its test source set.
- These annotated DAOs serve as input for the `jdbc-plus-plus` annotation processor.
- The annotation processor generates code based on these DAO definitions, and the generated code is consumed and validated within the sample module's test context.
- Do not assume that other submodules have independent test suites.

### Validation Rules
- Verify that annotation processing runs correctly for the sample module's test source set.
- Verify that generated sources are compiled and available to the sample module's tests.
- Before considering a change complete, validate it through the `jdbc-plus-plus-sample` module.
- Run the sample module build to verify that annotation processing generates valid, compilable code from the annotated test DAOs.
- Run the sample module tests to verify the behavior of the generated code.
- When modifying annotations, processor logic, or generated code, inspect the affected annotated DAOs and verify that their generated implementations remain compatible.
- Do not modify generated files manually to fix compilation or test failures.
- Do not create or introduce independent test suites in other modules unless explicitly requested.

## Test Execution Strategy

- The `jdbc-plus-plus-sample` module currently contains the primary test suite, including database integration tests using Testcontainers.
- Do not automatically execute the full test suite during routine development tasks.
- Prioritize compilation and annotation processing checks to detect generated-code and compilation errors.
- Do not assume that successful compilation guarantees correct runtime behavior.
- After implementing changes, clearly report that integration tests have not been executed.
- Provide the exact Gradle command needed for the developer to execute the integration tests manually.
- Never report unexecuted tests as passing.
- Never disable, skip, or modify existing tests solely to avoid infrastructure-related failures.
- If the developer explicitly requests test execution, run the requested tests and investigate failures normally.

### Gradle Commands
- List available modules: `./gradlew projects`
- Build and test the sample module: `./gradlew :jdbc-plus-plus-sample:clean :jdbc-plus-plus-sample:build`
- Run only sample tests: `./gradlew :jdbc-plus-plus-sample:test`

## Code Conventions
- Follow existing Java code conventions.
- Prefer existing libraries and patterns over introducing new dependencies.
- Keep code maintainable and avoid unnecessary abstractions.
- Respect JSpecify annotations and nullness contracts.
- Preserve null-safety guarantees across module boundaries.

## Documentation
- Read and understand existing Javadocs before modifying annotations or their behavior.
- Treat Javadocs as an important source of truth for annotation contracts and expected behavior.
- Keep Javadocs updated whenever public annotations, their attributes, or their behavior change.
- Ensure generated code behavior remains consistent with the documented annotation contracts.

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
- Do not perform redundant searches or repeat analyses that have already produced sufficient evidence.
- Reuse findings and architectural understanding from earlier steps in the current task.
- Ask for clarification only when a missing requirement materially affects the implementation.

### Task Execution Efficiency

- Before acting, identify the minimum set of files and modules required for the task.
- Prefer small, focused changes over broad refactoring.
- Do not investigate unrelated potential improvements while implementing an approved task.
- Do not run the same build, compilation, or validation command repeatedly unless code changes or a failure justify it.
- Do not automatically execute the full integration test suite.
- Prefer targeted Gradle tasks and relevant compilation checks.
- Avoid unnecessary intermediate reports. Provide concise progress updates only when they communicate a relevant finding, decision, blocker, or completed milestone.

### Response Format

- Keep progress reports concise and factual.
- Summarize only relevant changes, decisions, and validation results.
- For code reviews, prioritize actionable findings over lengthy descriptions.
- Do not repeat the task requirements or project instructions in the final report.
- Clearly distinguish verified facts, assumptions, and recommendations.
- Report only tests and commands that were actually executed.