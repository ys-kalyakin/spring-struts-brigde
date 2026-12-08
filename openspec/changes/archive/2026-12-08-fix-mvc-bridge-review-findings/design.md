# Design

## Context

See `proposal.md` — Why for the review findings and their verification. The
relevant mechanics of the current tree (Spring Framework 7.0.10, Boot 4.0.9):

- `StrutsHandlerMapping` extends `AbstractHandlerMapping`, defaults
  `servletMapping` to `*.do`, parses it in `initApplicationContext`, and already
  auto-detects `MappedInterceptor` beans through the base class.
- `StrutsHandlerAdapter.handle` returns `null` after the request processor has
  written the response. Spring's `HandlerAdapter` contract explicitly allows
  `null` for a directly handled request, and `DispatcherServlet.doDispatch`
  calls `applyPostHandle` and `triggerAfterCompletion` regardless of the
  `ModelAndView` value.
- The starter registers `dispatcherServletRegistration` for the configured
  Struts mapping and keeps the `ActionServlet` facade in a disabled
  `ServletRegistrationBean`. `StrutsEngineConfiguration` declares one
  `strutsHandlerMapping` bean.
- `StrutsEngineInitializer` and the starter both target the
  `springRequestContext` filter name; the starter's `FilterRegistrationBean`
  wins in Boot mode, and the initializer backs off. The filter only exposes
  `RequestContextHolder` for direct JSP requests.

## Goals / Non-Goals

**Goals:**

- Make the interceptors that Spring MVC applies to controller requests apply to
  Struts action requests too, including `WebMvcConfigurer.addInterceptors`
  registrations and their path patterns.
- Make the effective mapping visible at startup and make an explicitly disabled
  mapping loud enough to diagnose.
- Lock the reviewed-but-intended facade/filter behavior into specs and docs so
  it is not reported as a defect again.
- Add regression coverage for the findings that do not need a code change.

**Non-Goals:**

- Adding a configurable filter list or a second filter chain; the built-in
  filter stays additive.
- Registering the `ActionServlet` as a request-handling servlet or changing the
  `DispatcherServlet`-owned mapping.
- Synchronizing the manual-mode mapping from `spring.struts1.*`; the starter
  owns that property, as recorded in the previous handler-mapping change.
- Building a new public interceptor-registration API. `StrutsHandlerMapping`
  already inherits `setInterceptors`, and applications can keep using it.

## Decisions

### 1. Bridge interceptors from `RequestMappingHandlerMapping` at request time

`StrutsHandlerMapping` overrides `getHandlerExecutionChain` and appends the
interceptors returned by `RequestMappingHandlerMapping.getAdaptedInterceptors()`
that are not already in the chain. The MVC mapping is resolved lazily from the
application context with `getBeanProvider(...).getIfUnique()`; the adapted array
is cached after the first successful resolution.

Why this shape:

- `WebMvcConfigurer.addInterceptors` registrations are not beans. They exist
  only inside the `RequestMappingHandlerMapping` built by Spring MVC;
  `getAdaptedInterceptors()` is the public API that exposes them, already
  adapted and with `MappedInterceptor` path patterns preserved.
- Resolving at request time avoids bean-creation order. Copying in
  `initApplicationContext`, in a `BeanPostProcessor`, or in
  `StrutsBootConfigurer` can run before the MVC mapping is initialized; the
  lazy lookup runs after the context is refreshed.
- `getIfUnique()` avoids silently applying interceptors from an unrelated
  `RequestMappingHandlerMapping` when an application has several. When the
  result is not unique, the bridge is a no-op and the application can call
  `setInterceptors` directly.

The chain keeps the Struts mapping's own interceptors first and appends the MVC
ones in their registration order. Duplicates are removed by identity using
`HandlerExecutionChain.getInterceptorList()`; this covers a `MappedInterceptor`
bean that both mappings detect. Spring's own
`ConversionServiceExposingInterceptor` and
`ResourceUrlProviderExposingInterceptor` are copied as well; they only expose
request attributes and are harmless for action requests. Filtering them by class
would be brittle and is not worth the code.

Alternatives considered:

- **Collect `HandlerInterceptor` / `MappedInterceptor` beans.** Simpler, but it
  misses the main review case — interceptors added through
  `WebMvcConfigurer.addInterceptors` are not beans — and it would apply beans
  that Spring MVC itself does not apply.
- **Capture the `InterceptorRegistry` in a `WebMvcConfigurer`.** Its
  `getInterceptors()` is protected, and multiple MVC configurations make the
  captured registry unreliable.
- **Copy interceptors during initialization.** Order-dependent and can miss the
  MVC mapping; rejected.
- **Document that MVC interceptors do not apply.** Rejected: the migration guide
  recommends Spring MVC interceptors for logic outside the request-processor
  hooks, and authentication/auditing interceptors silently skipping actions is
  a security-relevant gap.

### 2. Log the mapping at startup, warn only when it is explicitly null

`initApplicationContext` logs an INFO line naming the effective servlet mapping
after parsing succeeds. `parseServletMapping` logs a WARN when `servletMapping`
is null and leaves routing disabled. The INFO line is emitted only for a
non-null mapping, so a null configuration produces the WARN alone rather than an
INFO claiming success. A malformed non-null mapping keeps throwing the existing
`IllegalArgumentException`; turning that into a log would hide a startup bug.

WARN rather than fail-fast for null: `setServletMapping(null)` is a public API
and may be used deliberately to disable action routing. The default is non-null,
so normal applications see only the INFO line. The review's suggestion of an
exception is therefore narrowed to the malformed-value path, which already
throws.

### 3. Codify the facade and filter semantics instead of changing them

The `ActionServlet` is initialized by `StrutsEngineInitializer` and kept out of
servlet registration by `actionServletFacade.setEnabled(false)`. The
`DispatcherServlet` owns the mapping, and `StrutsHandlerMapping` does the
routing. The `RequestContextFilter` is registered under
`springRequestContext` for JSP request-scoped access; it neither replaces nor
disables application filters.

These are intended behaviors, not defects. They are recorded as new
requirements in the `spring-boot-starter` delta and explained in
`docs/configuration.md`. The starter tests assert the disabled facade
registration, the single front-servlet registration, and the presence of the
filter under its stable name. No production code changes for these findings.

### 4. Regression tests for the findings that are already correct

- **Finding 1 (null mapping):** assert a freshly constructed mapping reports
  `*.do` and routes `/Welcome.do`; the existing starter test already covers the
  Boot path, so add the core default assertion next to the precedence tests.
- **Finding 2 (null `ModelAndView`):** the interceptor integration test asserts
  `preHandle`, `postHandle`, and `afterCompletion` all run around an action,
  proving that the adapter's `null` return does not skip the interceptor
  contract. No adapter change.
- **Finding 5 (ActionServlet registration):** assert the `actionServletFacade`
  registration is disabled and no other registration maps the facade to a
  request path; `dispatcherServletRegistration` remains the only mapping for the
  Struts pattern.
- **Finding 7 (duplicate bean):** assert the starter context has a single
  `StrutsHandlerMapping` bean, not just a bean with that name.

## Risks / Trade-offs

- [MVC interceptors now run for action requests] → This is the intended parity.
  An interceptor that assumed a controller handler can exclude the Struts
  pattern through `addPathPatterns` / `excludePathPatterns`, or be removed from
  the MVC registry. The migration guide will state the new behavior.
- [Spring's internal MVC interceptors are copied too] → They only expose request
  attributes; no action lifecycle is changed. Class-based filtering was rejected
  as brittle.
- [Several `RequestMappingHandlerMapping` beans] → `getIfUnique()` yields no
  bridge; applications with multiple MVC dispatchers can call
  `setInterceptors` on the Struts mapping explicitly. This is documented as a
  limitation.
- [Lazy cache captures the interceptor array once] → MVC interceptors are
  immutable after context refresh, and requests only arrive after refresh. No
  invalidation hook is needed.
- [INFO/WARN assertions can be brittle] → Capture logs in a Boot test with
  `OutputCaptureExtension` and assert on the mapping value, not on the full
  line.
- [Interceptors run after Struts-specific interceptors] → The order is
  documented; applications with both kinds can set the Struts-specific ones
  knowing they run first.
- [Manual parent/child context split] → The bridge only sees a
  `RequestMappingHandlerMapping` in the same context; a manual setup with the
  MVC mapping in a child context keeps the old behavior and can configure the
  mapping explicitly. Out of scope for this change.

## Migration Plan

No data or public API migration. This is a patch-level behavior addition:

1. Ship the interceptor bridge and diagnostics.
2. Update the configuration and migration docs.
3. Applications that relied on MVC interceptors being skipped for action
   requests must exclude the Struts URL pattern from those interceptors; this
   is called out in the migration guide.

Rollback is a revert of the bridge; the diagnostic log lines are harmless to
keep.
