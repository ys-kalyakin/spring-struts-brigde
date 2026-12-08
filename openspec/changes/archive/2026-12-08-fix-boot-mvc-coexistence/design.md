# Design

## Context

See `proposal.md` - Why. The starter currently registers the `DispatcherServlet` only for the first Struts pattern plus `/error`; the Tomcat default servlet owns `/`, so Spring MVC, Actuator and Boot static resources outside the Struts pattern never reach the `DispatcherServlet`. `StrutsHandlerMapping` holds one pattern, `StrutsBootConfigurer` reads raw `Environment` keys, and the message/locale/multipart bridges stop at the first integration point.

## Goals / Non-Goals

**Goals:**

- Keep the classic `*.do`/`/action/*` routing while making Spring MVC, Actuator, Boot static resources and webapp-root resources reachable.
- Make the bound `spring.struts1.*` properties the single source for registration and routing.
- Make the Spring `MessageSource` bridge contract-compliant and compatible with Boot's own source.
- Make `spring:message` follow the Struts session locale.
- Support an explicit Spring multipart mode without changing the classic default.

**Non-Goals:**

- Changing the Struts handler-mapping precedence or interceptor behavior.
- Reworking the tag libraries' own message resolution beyond the locale/locale-source bridge.
- Adding a separate management server or Actuator dependency to production artifacts.
- Supporting multiple DispatcherServlet instances or a non-root servlet path property.

## Decisions

### 1. Register the front servlet at `/` and keep Struts patterns in the handler mapping

`Struts1AutoConfiguration.dispatcherServletRegistration` registers the `DispatcherServlet` with the configured Struts patterns plus `/` (deduplicated). The Struts patterns remain the routing contract for `StrutsHandlerMapping`; `/` only makes the servlet the front door for the rest of Spring MVC. The `/error` addition becomes unnecessary because `/` covers it; keep it only when a user opts out of the root mapping.

The embedded `DefaultServletInitializer` is skipped when the root mapping is active: Boot's `WebMvcAutoConfiguration` resource handler already includes the servlet context root (`/`) and the container's JSP servlet still owns `*.jsp`, so webapp-root static resources and JSPs remain reachable without a second `/` mapping. On a standalone container the container default servlet exists and is untouched.

Alternative: map only the Struts patterns and add a separate `ResourceHttpRequestHandler`/management servlet. Rejected because Actuator and arbitrary Spring MVC controllers need the same `DispatcherServlet`, and a second servlet duplicates context/error handling.

### 2. One handler mapping for all configured patterns

`StrutsHandlerMapping` stores a list of parsed patterns instead of one `servletMapping`. `getHandlerInternal` tries each pattern and strips its suffix/prefix; the first match wins. `Globals.SERVLET_KEY` keeps the first pattern for URL generation, because a classic JSP has one servlet mapping for links; routing accepts all. `getServletMapping()` remains for compatibility and returns the first pattern. The starter passes the full list from `Struts1Properties`; manual `StrutsEngineConfiguration` binds the same list through `Binder` (or keeps the first pattern when no binder is available).

Alternative: one handler-mapping bean per pattern. Rejected because handler order and interceptor application would need coordination, and a single mapping already owns module selection.

### 3. Bind properties through Spring Boot's Binder

`StrutsBootConfigurer` and `StrutsEngineConfiguration` stop reading raw `Environment` keys for routing and processor settings. They use `Binder.get(environment).bind("spring.struts1.mapping.url-pattern", Bindable.listOf(String.class))` and the scalar `request-processor` key. This honors relaxed names and YAML lists and matches the typed `Struts1Properties` used by the servlet registration. A missing value falls back to `*.do`; a malformed value keeps the existing startup failure.

### 4. MessageSource: contract first, then composition

`MessageResourcesMessageSource` becomes a pure Spring source: missing code without default throws `NoSuchMessageException`, missing code with default returns the default. The classic `???locale.key???` format stays in `PropertyMessageResources` for Struts tags only.

For coexistence, the registrar registers a `StrutsMessageSource` (application source first, Struts bundle second). When no application `messageSource` exists, it becomes the primary source. When the application source is an `AbstractMessageSource`, the Struts source is attached as its parent; when it is not, the application source stays primary and the Struts bundles remain available under their names, with a startup warning. Named bundles are registered as aliases of their `strutsMessageSource:<prefix><key>` beans when the key is free.

`PropertyMessageResources` receives the application `MessageSource` when one is available and is not the Struts bridge, so Struts actions use the application's source. The bridge's own source is not injected back, avoiding recursion.

Alternative: always replace the primary `messageSource`. Rejected because it would hide Boot's application messages and validation messages.

### 5. Locale bridge through LocaleContextHolder

`RequestProcessor.processLocale` already resolves the session locale. After resolving it, set `LocaleContextHolder.setLocale(locale)` for the current request. `DispatcherServlet` restores the previous context after the request, so the bridge does not leak between requests. `spring:message` and other `RequestContext` users then see the Struts locale. A request without a session locale keeps the resolver's value.

Alternative: replace Boot's `LocaleResolver` with a custom session resolver. Rejected because it changes application-wide locale behavior and does not cover direct JSP requests as directly.

### 6. Explicit multipart mode

Add `spring.struts1.multipart.mode` with values `classic` (default) and `spring`. In `classic` mode the existing guard stays: Boot multipart auto-configuration is disabled and the engine parses multipart with `<controller>` limits. In `spring` mode the starter does not register the guard and ensures a Spring `MultipartResolver` (the user's or `StandardServletMultipartResolver`); the engine adapts the resolved parts through `SpringMultipartRequestHandler`, and the resolver's limits apply to both Spring MVC and Struts. The mode is documented in the starter properties and migration guide.

Alternative: always use the Spring resolver. Rejected because it silently loses classic `<controller>` limits and changes existing upload behavior.

## Risks / Trade-offs

- [Root servlet mapping changes container routing for every path] -> Boot's resource handler and JSP servlet cover the classic paths; add integration tests for JSP, webapp static, classpath static, REST and Actuator; keep the default servlet initializer only for non-root mode.
- [A user-defined `MultipartResolver` may conflict with the guard] -> The mode property makes the choice explicit; the guard backs off in `spring` mode.
- [MessageSource parent attachment only works for `AbstractMessageSource`] -> Log a warning and document named-bundle access for other implementations.
- [LocaleContextHolder set inside the pipeline may surprise custom code] -> DispatcherServlet restores the previous context; add tests for nested forwards and direct JSP requests.
- [Multiple patterns and URL generation can diverge] -> Use the first pattern for generated URLs and document that limitation; routing still accepts all patterns.

## Migration Plan

Default behavior changes only for paths outside the Struts mapping: they now reach Spring MVC instead of the container default servlet. Applications that relied on the container default servlet for a path should add a Spring resource handler or keep the old mapping via a future opt-out property. Multipart stays classic unless the new mode is set. MessageSource missing-key behavior changes to the Spring contract; applications that relied on the classic format from `spring:message` should use Struts tags for that bundle. Rollback is configuration-only.

## Open Questions

None.
