# Tasks

## 1. Front servlet root mapping and coexistence

- [ ] 1.1 Register the `DispatcherServlet` with the configured Struts patterns plus `/`, deduplicated, and skip `DefaultServletInitializer` when the root mapping is active. Verify a Boot server test where `/welcome.do`, `/api/ping`, `/app.css`, and `/pages/test.jsp` all respond.
- [ ] 1.2 Add a Boot Actuator test-scope dependency and an integration test for `/actuator/health` under the root mapping. Verify with `./mvnw -pl spring-struts1-starter test`.
- [ ] 1.3 Document the root mapping and the classic webapp resource behavior in `docs/configuration.md` and `docs/MIGRATION.md`. Verify against the tests from 1.1 and 1.2.

## 2. Typed and relaxed property binding

- [ ] 2.1 Replace raw `Environment.getProperty` lookups in `StrutsBootConfigurer` and `StrutsEngineConfiguration` with Spring Boot `Binder` binding for the mapping list and `request-processor`; keep `*.do` as the fallback. Verify with tests for kebab-case, camelCase, and YAML-list property forms.
- [ ] 2.2 Add starter property tests that assert the servlet registration and handler mapping receive the same list for a YAML list and a camelCase name. Verify with `./mvnw -pl spring-struts1-starter -Dtest=Struts1PropertiesTest,Struts1AutoConfigurationTest test`.

## 3. Multiple Struts patterns

- [ ] 3.1 Refactor `StrutsHandlerMapping` to hold and try a list of parsed patterns; keep the first pattern for `Globals.SERVLET_KEY` and URL generation. Verify `/x.do`, `/action/x`, and a module-prefixed path all route to the expected action.
- [ ] 3.2 Add core tests for multiple patterns, module prefixes, and non-Struts paths staying with Spring MVC. Verify with `./mvnw -pl spring-struts1-core -Dtest=StrutsHandlerMappingTest,HandlerMappingPrecedenceTest test`.
- [ ] 3.3 Document the list behavior and the first-pattern URL-generation rule. Verify against the tests from 3.1 and 3.2.

## 4. Spring MessageSource coexistence

- [ ] 4.1 Make `MessageResourcesMessageSource` follow the Spring contract: throw `NoSuchMessageException` for a missing code without default and return the default when supplied. Keep the classic format only in `PropertyMessageResources`. Verify with `MessageResourcesMessageSourceTest` and a `spring:message` JSP test.
- [ ] 4.2 Add a `StrutsMessageSource`/parent attachment so an application `messageSource` stays primary while Struts keys remain reachable; register named bundles as aliases when free. Verify with a Boot test that has both `messages.properties` and a Struts bundle.
- [ ] 4.3 Inject the application `MessageSource` into `PropertyMessageResources` when it is not the Struts bridge. Verify with a core test using a custom `MessageSource`.
- [ ] 4.4 Document the MessageSource contract and coexistence rules in `docs/configuration.md` and `docs/MIGRATION.md`. Verify against the tests from 4.1-4.3.

## 5. Locale bridge

- [ ] 5.1 Set `LocaleContextHolder` to the Struts session locale in `RequestProcessor.processLocale` and cover session-locale and request-locale cases. Verify with a JSP test that changes the locale through Struts and then reads `spring:message`.
- [ ] 5.2 Document the locale bridge in the tag library and migration guides. Verify against the test from 5.1.

## 6. Multipart modes

- [ ] 6.1 Add `spring.struts1.multipart.mode` (`classic` default, `spring` opt-in); in `spring` mode register/use a Spring `MultipartResolver` and skip the guard. Verify Spring MVC `MultipartFile` and Struts `FormFile` in the same Boot test.
- [ ] 6.2 Keep the classic mode default and test that `<controller>` limits still apply when no resolver is declared. Verify with `./mvnw -pl spring-struts1-starter test`.
- [ ] 6.3 Document the two multipart modes and their limit behavior in `docs/configuration.md` and `docs/MIGRATION.md`. Verify against the tests from 6.1 and 6.2.

## 7. Full verification

- [ ] 7.1 Run `./mvnw verify` and confirm tests, Checkstyle, and SpotBugs pass.
- [ ] 7.2 Run `openspec validate fix-boot-mvc-coexistence --strict`.

## Workflow follow-up

- Archive the change after review.
- Verify the archived result.
