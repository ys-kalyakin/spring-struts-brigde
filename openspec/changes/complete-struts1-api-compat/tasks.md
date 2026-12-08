# Tasks

## 1. Action and message API

- [ ] 1.1 Add `Action` convenience methods (`addErrors`, `addMessages`, `generateToken`, `getErrors`, `getMessages`, `setLocale`, `LOGIN`) and the non-abstract `execute(ServletRequest, ServletResponse)` overload. Verify with unit tests for merge, token, locale, and default execute behavior.
- [ ] 1.2 Add `ActionMessages`/`ActionErrors` copy constructors and the protected `ActionMessageItem` surface. Verify with copy tests that preserve properties, order, and messages.
- [ ] 1.3 Document the completed action/message API in the compatibility matrix. Verify against the tests from 1.1 and 1.2.

## 2. RequestUtils and configuration API

- [ ] 2.1 Add `RequestUtils.absoluteURL`, `actionURL`, `printableURL`, and `serverURL`. Verify with unit tests for context path, servlet mapping, module prefix, and server URL.
- [ ] 2.2 Add the remaining `ActionConfig`/`ForwardConfig`, `FormBeanConfig`, `ModuleConfig`, `PropertyMessageResources`, and `Globals` public members. Verify with compile and behavior tests.
- [ ] 2.3 Document the completed utility/configuration API and the chain/dispatcher exclusions. Verify against the tests from 2.1 and 2.2.

## 3. Public compatibility classes

- [ ] 3.1 Port `ImageButtonBean`, `Constants`, `ConfigHelper`, `ConfigHelperInterface`, `ModuleConfigPostProcessor`, `ServletContextWriter`, `ForwardingActionForward`, `RedirectingActionForward`, `RequestActionMapping`, and `SessionActionMapping`. Verify with compile tests and focused behavior tests.
- [ ] 3.2 Add `ImageButtonBean` population from `image.x`/`image.y` and `isSelected` behavior. Verify with a form-populate test.
- [ ] 3.3 Document the new public classes in the compatibility matrix. Verify against the tests from 3.1 and 3.2.

## 4. Classic ActionServlet mode

- [ ] 4.1 Extract the per-module processor creation/caching into a `RequestProcessorRegistry` shared by `StrutsHandlerAdapter` and `ActionServlet`. Verify Boot behavior is unchanged with `./mvnw -pl spring-struts1-starter test`.
- [ ] 4.2 Add the no-context fallback to `StrutsInstanceResolver` for classic mode. Verify direct action/form/processor creation with a unit test.
- [ ] 4.3 Implement `ActionServlet.initServlet`, `process`, `doGet`, `doPost`, `getRequestProcessor`, the module init hooks, and `ModuleConfigPostProcessor` plugin invocation. Verify a classic `web.xml` integration test for `/Welcome.do` and a module path.
- [ ] 4.4 Document classic `web.xml` mode, its lack of Spring DI, and the mapping discovery rule in `docs/MIGRATION.md`. Verify against the test from 4.3.

## 5. Classic RequestProcessor type

- [ ] 5.1 Add `org.apache.struts.action.RequestProcessor` as a compatibility subclass of the engine processor and bridge the supported hooks; accept it in `ControllerConfigValidator`. Verify an existing-style subclass compiles and handles a module.
- [ ] 5.2 Document the supported and unsupported classic hooks in the migration guide. Verify against the test from 5.1.

## 6. Tiles compatibility classes

- [ ] 6.1 Add `TilesRequestProcessor` and `RedeployableActionServlet` with the reference public types; accept `TilesRequestProcessor` as `processorClass`. Verify with a Tiles startup test and a compile test.
- [ ] 6.2 Document the Tiles compatibility classes and the `TilesPreProcessor` exclusion. Verify against the test from 6.1.

## 7. Compile-compatibility fixture and full verification

- [ ] 7.1 Add a test fixture that imports and uses the completed API, including an action subclass, custom processor, custom servlet, image button, config helper, and Tiles classes. Verify with `./mvnw test-compile`.
- [ ] 7.2 Run `./mvnw verify` and confirm tests, Checkstyle, and SpotBugs pass.
- [ ] 7.3 Run `openspec validate complete-struts1-api-compat --strict`.

## Workflow follow-up

- Archive the change after review.
- Verify the archived result.
