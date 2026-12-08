# Tasks

## 1. Manual mapping configuration

- [x] 1.1 Change `StrutsEngineConfiguration.strutsHandlerMapping` to accept an `Environment`, read the first `spring.struts1.mapping.url-pattern` value, and call `setServletMapping`; keep `*.do` as the default. Add a core test for property and default. Verify with `./mvnw -pl spring-struts1-core -Dtest=StrutsEngineConfigurationTest test`.
- [x] 1.2 Document that the mapping property also applies to manual `@Import(StrutsEngineConfiguration.class)` in `docs/configuration.md` and the migration property table. Verify against the test from 1.1.

## 2. Diagnostics

- [x] 2.1 Add a one-time WARN in `StrutsHandlerMapping` for a path that matches the servlet mapping but has no action mapping; keep later misses at DEBUG. Extend a starter server test with captured output to assert the WARN names the path and mapping and appears once. Verify with `./mvnw -pl spring-struts1-starter -Dtest=StarterBootServerTest test`.
- [x] 2.2 Log the front servlet name and its property patterns at INFO when `dispatcherServletRegistration` is created. Extend the starter output-capture test to assert the line. Verify with `./mvnw -pl spring-struts1-starter -Dtest=Struts1AutoConfigurationTest test`.

## 3. Default request processor property

- [x] 3.1 Add `spring.struts1.request-processor` to `Struts1Properties`, add `ActionServlet.setDefaultProcessorClass`, and apply the default in `initModuleConfig` only when the module's `processorClass` is built-in. Wire the property from `StrutsBootConfigurer`. Verify with `./mvnw -pl spring-struts1-starter -DskipTests compile`.
- [x] 3.2 Add a test processor/fixture and starter tests: the property applies to a module without a custom class, and an explicit XML `processorClass` wins. Verify with `./mvnw -pl spring-struts1-starter -Dtest=Struts1AutoConfigurationTest,StarterBootServerTest test`.
- [x] 3.3 Add the property to `docs/configuration.md` and `docs/MIGRATION.md`. Verify against the tests from 3.2.

## 4. Custom processor lifecycle

- [x] 4.1 Extend `RequestProcessorExtensionTest` so a custom processor captures `servletContext` in `@PostConstruct` and asserts it is available; keep the existing init assertions. Verify with `./mvnw -pl spring-struts1-core -Dtest=RequestProcessorExtensionTest test`.
- [x] 4.2 Document the `ServletContextAware` / `init` lifecycle in `docs/configuration.md` and `docs/MIGRATION.md`. Verify against the test from 4.1.

## 5. Full verification

- [x] 5.1 Run `./mvnw verify` and confirm tests, Checkstyle, and SpotBugs pass.
- [x] 5.2 Run `openspec validate fix-remaining-struts-mvc-gaps --strict`.

## Workflow follow-up

- Archive the change after review.
- Verify the archived result.
