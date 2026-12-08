# Tasks

## 1. Default handler-mapping precedence

- [x] 1.1 Set `Ordered.HIGHEST_PRECEDENCE` as the default order in the `StrutsHandlerMapping` constructor, with a one-line comment explaining that catch-all Spring MVC resource mappings must not consume the Struts servlet mapping. Add a unit test asserting that a newly constructed mapping reports `Ordered.HIGHEST_PRECEDENCE`. Verify with `./mvnw -pl spring-struts1-core -Dtest=StrutsHandlerMappingTest test`.
- [x] 1.2 Confirm an application can still override the order through `setOrder` and that the starter's existing `StrutsBootConfigurer` assignment remains compatible. Verify with the existing core and starter tests that construct or configure the mapping.

## 2. Coexistence with Spring MVC REST and resources

- [x] 2.1 Add a request-level integration fixture with a `DispatcherServlet` mapped to `/`, `StrutsEngineConfiguration`, `@EnableWebMvc`, a REST controller, a `/**` resource handler, and a minimal struts-config with one action. Verify the fixture starts on `TomcatTestServer`.
- [x] 2.2 Add the integration test assertions: `GET /Welcome.do` reaches the action and returns 200, `GET /api/...` reaches the REST controller, and `GET /Missing.do` returns 404. Verify the test fails when the mapping is temporarily left at the old lowest precedence and passes with the new default.

## 3. Full verification

- [x] 3.1 Run `./mvnw verify` for the reactor and confirm all tests, Checkstyle, and SpotBugs pass.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
