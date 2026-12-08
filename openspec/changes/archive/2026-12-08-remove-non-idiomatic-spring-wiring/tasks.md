# Tasks

## 1. Engine configuration boundaries

- [x] 1.1 Restrict `StrutsBootConfigurer` to engine `ServletConfigAware` beans and verify an application bean keeps its own config (`StrutsBootConfigurerTest`).
- [x] 1.2 Skip the initializer's late filter/listener registration when the starter registration beans exist and verify no `ServletContext` registration is attempted (`StrutsEngineInitializerTest`).
- [x] 1.3 Append the Struts source to an existing message-source parent chain and verify resolution through the application source (`StrutsBootConfigurerTest`).

## 2. Engine collaboration

- [x] 2.1 Refactor `StrutsHandlerAdapter` to compose a built-in `RequestProcessor` instead of extending it and verify the handler and definition-forward tests.
- [x] 2.2 Inject the shared `StrutsInstanceResolver` into `ActionServlet` and apply `spring.struts1.request-processor` in manual imports; verify with `StrutsEngineConfigurationTest`.
- [x] 2.3 Replace the bean-name Boot check with the `StrutsBootMode` marker and verify the registrar's Boot-mode test.

## 3. Boot and Tiles integration

- [x] 3.1 Apply Boot `spring.mvc.*` properties to the front `DispatcherServlet` and verify the fields through `Struts1AutoConfigurationTest`.
- [x] 3.2 Register the Tiles definition resolver as a bean definition and let a user resolver win; verify `TilesPluginTest`.
- [x] 3.3 Delete the unused `DefaultServletInitializer` and verify the starter compiles without references.

## 4. Verification

- [x] 4.1 Run `./mvnw verify` and confirm tests, Checkstyle, and SpotBugs pass.
- [x] 4.2 Run `openspec validate remove-non-idiomatic-spring-wiring --strict`.

## Workflow follow-up

- Archive the change after review.
- Verify the archived result.
