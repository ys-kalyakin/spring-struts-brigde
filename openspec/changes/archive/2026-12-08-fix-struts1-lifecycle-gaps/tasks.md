# Tasks

## 1. Configuration model and fail-fast validation

- [x] 1.1 Add `PopulateEvent` constants and `InvalidCancelException`; add `singleton`, `populate`, `reset`, `resetNames`, `populateNames`, and `dispatcher` to `ActionConfig`, and `canReuse`/`getDynamic` to `FormBeanConfig`. Verify with `./mvnw -pl spring-struts1-core -Dtest=ActionConfigTest,FormBeanConfigTest test`.
- [x] 1.2 Add `ActionConfigValidator` for action-level `catalog`/`command` and unavailable `dispatcher`; call it from `ActionServlet.initModuleConfig` and `StrutsEngineRegistrar.parseModule` so both startup paths fail with the property, value, action path, and module prefix. Verify with `./mvnw -pl spring-struts1-core -Dtest=ActionConfigValidatorTest,ActionServletConfigTest test`.
- [x] 1.3 Add parser and startup tests for the new attributes and the fail-fast errors; verify with `./mvnw -pl spring-struts1-core test`.

## 2. Authorization and unknown mappings

- [x] 2.1 Add `processRoles(request, response, mapping)` to `org.apache.struts.spring.RequestProcessor`, call it after mapping selection, and return 403 without populate/validate/execute when no listed role matches. Verify with a core integration test using `HttpServletRequest.isUserInRole`.
- [x] 2.2 Add unknown-mapping fallback to `StrutsHandlerMapping` and a shared helper for the classic processor; verify an unmatched path reaches the `unknown="true"` action and a path without one returns 404. Verify with `./mvnw -pl spring-struts1-core -Dtest=StrutsHandlerMappingTest,EngineRequestProcessingTest test`.

## 3. Action instance scope

- [x] 3.1 Make `StrutsInstanceResolver.resolveAction` honor `ActionConfig.isSingleton()`: create a Spring-processed instance per request for `singleton="false"`, reuse the singleton bean otherwise. Verify with a core test that checks distinct instances and injected dependencies.
- [x] 3.2 Update the migration guide to state that the mapping's `singleton` flag wins over an explicitly registered singleton bean. Verify the documented statement against the test from 3.1.

## 4. Safe cancel handling

- [x] 4.1 Check `Globals.CANCEL_KEY` in `processValidate`: skip validation only for `cancellable="true"`, otherwise throw `InvalidCancelException`; keep declarative exception handling. Verify with tests for cancellable, non-cancellable, and ordinary requests.
- [x] 4.2 Update `docs/security.md` and `docs/MIGRATION.md` to describe the opt-in cancel rule and the `InvalidCancelException` behavior. Verify against the tests from 4.1.

## 5. Selective populate and reset

- [x] 5.1 Add `RequestUtils.isRequestForwarded`, `isRequestIncluded`, and `isRequestChained`; implement the reference `all`/`none`/`request`/`forward`/`include`/`chain`/`cancel` selector logic in `RequestProcessor` before reset and populate. Verify with tests for ordinary, forwarded, included, and `none` requests.
- [x] 5.2 Document the action-level selectors in the migration guide. Verify against the tests from 5.1.

## 6. Session messages and form reuse

- [x] 6.1 Add `processCachedMessages` and `Action.saveMessages(HttpSession, ActionMessages)`; remove accessed session messages under `Globals.MESSAGE_KEY` and `Globals.ERROR_KEY` before routing. Verify with tests for accessed and unaccessed messages.
- [x] 6.2 Use `FormBeanConfig.canReuse` in `processActionForm` and cover compatible and incompatible session instances. Verify with `./mvnw -pl spring-struts1-core test`.

## 7. Request processor hooks

- [x] 7.1 Refactor `RequestProcessor.process` to call protected `processRoles`, `processActionCreate`, `processCachedMessages`, `processForward`, and `processInclude` hooks while preserving the existing transition order. Verify with a custom-processor test that overrides each hook.
- [x] 7.2 Document the new hooks in `docs/configuration.md` and the migration guide's custom-processor section. Verify against the test from 7.1.

## 8. Integration and full verification

- [x] 8.1 Add integration coverage in `spring-struts1-apps` for roles, unknown mapping, non-singleton action, cancel, and selective populate/reset. Verify with `./mvnw -pl spring-struts1-apps -am test`.
- [x] 8.2 Run `./mvnw verify` and confirm tests, Checkstyle, and SpotBugs pass.
- [x] 8.3 Run `openspec validate fix-struts1-lifecycle-gaps --strict`.

## Workflow follow-up

- Archive the change after review.
- Verify the archived result.
