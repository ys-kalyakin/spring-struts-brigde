# Tasks

## 1. Request processor extension point

- [x] 1.1 Add `org.apache.struts.spring.RequestProcessor` with the request pipeline moved from `StrutsHandlerAdapter`, a final `process(...)` orchestrator, `init`/`destroy`, `processPreprocess`, and `processActionPerform` hooks; verify with `./mvnw -pl spring-struts1-core -Dtest=DefinitionForwardHookTest,SessionFormLifecycleConcurrencyTest test` that the inherited methods keep current behavior.
- [x] 1.2 Make `StrutsHandlerAdapter` extend the new base class, select one custom processor per module with a thread-safe cache, use itself for the default/Tiles classes, and destroy custom processors at shutdown; add a unit test proving per-module selection, single initialization, and destroy, and run it.
- [x] 1.3 Add `StrutsInstanceResolver.createRequestProcessor(...)` using the context's autowire-capable bean factory so processor dependencies are injected; add a test with a processor depending on a Spring bean and verify the injected value is available on the first request.

## 2. Configuration validation

- [x] 2.1 Update `ControllerConfigValidator` to accept classes extending the new base type, load the configured class through the thread context class loader, distinguish class-not-found from wrong-supertype errors, and keep the built-in default/Tiles fast path; update `ControllerConfigValidatorTest` and verify it passes.
- [x] 2.2 Update the startup-path tests and fixtures (`ActionServletConfigTest`, `StrutsEngineRegistrarTest`, `StarterBootServerTest`) for the new validation message, add a starter fixture with a valid custom processor class, and verify the end-to-end starter test processes a request through that processor.

## 3. Documentation

- [x] 3.1 Update `docs/MIGRATION.md` and `docs/configuration.md`: document the new base type, per-module `<controller processorClass>`, the hook/lifecycle contract, thread-safety expectation, and the steps for porting a classic `RequestProcessor` subclass; verify the docs build with `pip install -r requirements-docs.txt && mkdocs build --strict`.

## 4. Integration verification

- [x] 4.1 Run `./mvnw -B -ntp verify` and confirm the full build passes, including the starter integration tests and static analysis.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result with `openspec validate --strict`.
