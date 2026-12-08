# Tasks

## 1. Interceptor bridge

- [x] 1.1 In `StrutsHandlerMapping`, override `getHandlerExecutionChain` to append the interceptors from the unique `RequestMappingHandlerMapping` in the application context, resolve and cache them lazily, and skip interceptors already present in the chain. Verify with `./mvnw -pl spring-struts1-core -DskipTests compile`.
- [x] 1.2 Add a server-level starter test whose application registers a `HandlerInterceptor` through `WebMvcConfigurer.addInterceptors`; assert `preHandle`, `postHandle`, and `afterCompletion` all run for a `/welcome.do` action request, including the proof that the adapter's `null` `ModelAndView` does not skip the contract. Verify with `./mvnw -pl spring-struts1-starter -Dtest=StarterBootServerTest test`.
- [x] 1.3 Add interceptor path-pattern and duplicate-suppression coverage: a `/api/**`-mapped interceptor must not run for `/welcome.do`, and an interceptor also declared as a `MappedInterceptor` bean must run once. Verify with the same starter test command.
- [x] 1.4 Document in `docs/configuration.md` that MVC interceptors apply to action requests, path patterns are honored, and Struts-specific interceptors run first; update `docs/MIGRATION.md` where it recommends a Spring MVC interceptor. Verify the documented behavior against the test from task 1.2.

## 2. Startup diagnostics

- [x] 2.1 Add an INFO log in `StrutsHandlerMapping.initApplicationContext` naming the effective servlet mapping for a non-null mapping, and a WARN in `parseServletMapping` when the mapping is null. Verify with `./mvnw -pl spring-struts1-core -DskipTests compile`.
- [x] 2.2 Add a starter test using `OutputCaptureExtension` that boots the engine and asserts the INFO line contains `*.do`; add a core test that explicitly sets a null mapping and asserts the WARN line (use a captured logger or a small test appender). Verify with `./mvnw -pl spring-struts1-core,spring-struts1-starter -Dtest=StrutsHandlerMappingTest,Struts1AutoConfigurationTest,StarterBootServerTest test`.

## 3. Facade, filter, and regression coverage

- [x] 3.1 Extend `Struts1AutoConfigurationTest` to assert a single `StrutsHandlerMapping` bean, a disabled `actionServletFacade` registration, and `dispatcherServletRegistration` as the only registration for the Struts pattern. Verify with `./mvnw -pl spring-struts1-starter -Dtest=Struts1AutoConfigurationTest test`.
- [x] 3.2 Extend the same starter test to assert the `springRequestContext` filter registration has URL pattern `/*`, and add an application filter bean to prove both filters coexist. Verify with the same command.
- [x] 3.3 Add a core assertion that a freshly constructed `StrutsHandlerMapping` reports `*.do` and routes action requests without an explicit setter; keep the existing precedence tests passing. Verify with `./mvnw -pl spring-struts1-core -Dtest=StrutsHandlerMappingTest test`.
- [x] 3.4 Document the `ActionServlet` facade / `DispatcherServlet` split and the additive `RequestContextFilter` in `docs/configuration.md`; verify the documented statements against the starter test assertions from tasks 3.1 and 3.2.

## 4. Full verification

- [x] 4.1 Run `./mvnw verify` for the reactor and confirm tests, Checkstyle, and SpotBugs pass.
- [x] 4.2 Run `openspec validate fix-mvc-bridge-review-findings --strict` and confirm the change has no validation errors.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
