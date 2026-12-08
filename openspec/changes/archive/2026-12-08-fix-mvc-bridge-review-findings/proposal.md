# Proposal

## Why

A code review of the Spring MVC bridge raised seven findings. Checked against the
current tree, four are not reproducible or describe intended behavior, while
three point at real gaps:

- **Not reproducible / intended (1, 2, 5, 7).** `StrutsHandlerMapping` already
  defaults to `*.do` and parses it during initialization, so `servletMapping` is
  never null in the reviewed flow. `StrutsHandlerAdapter.handle` returning `null`
  is the documented `HandlerAdapter` contract for a handler that writes the
  response itself; Spring Framework 7's `DispatcherServlet` still calls
  `postHandle` and `afterCompletion`. The `ActionServlet` is deliberately a
  facade: the starter registers a `DispatcherServlet` for the classic mapping and
  keeps the facade out of servlet registration. The starter declares one
  `strutsHandlerMapping` bean; the duplicate entry in the review's debug log is
  not reproducible from the current configuration.
- **Real gap (3).** Interceptors registered through
  `WebMvcConfigurer.addInterceptors` live only on `RequestMappingHandlerMapping`
  and never reach `StrutsHandlerMapping`. The migration guide recommends Spring
  MVC interceptors for logic that does not fit the request-processor hooks, so
  authentication, auditing, or tracing interceptors silently skip action
  requests.
- **Real observability gap (6).** A successfully initialized mapping leaves no
  INFO trace, and the only routing diagnostics are DEBUG lines. A mapping that
  is misconfigured or null produces 404s without an actionable startup message.
- **Documentation gap (4).** `RequestContextFilter` is registered on purpose to
  expose the request context to direct JSP requests; it is additive and does not
  replace the application's filters, but this is not stated anywhere.

## What Changes

- Apply the interceptors of the Spring MVC `RequestMappingHandlerMapping` (including
  `MappedInterceptor`s created from `WebMvcConfigurer.addInterceptors`) to
  requests routed to Struts actions, preserving path patterns and registration
  order and avoiding double execution.
- Log the effective Struts servlet mapping at INFO when `StrutsHandlerMapping`
  initializes, and log a WARN when the mapping is explicitly null and action
  routing is therefore disabled.
- Codify the intended `ActionServlet` facade and `RequestContextFilter` behavior
  in the starter specification, and document it in the configuration and
  migration guides.
- Add regression tests for the findings that are already correct: default `*.do`
  routing, `null` `ModelAndView` with MVC interceptors still running, exactly one
  `strutsHandlerMapping` bean, and no request-handling registration of the
  `ActionServlet`.
- Do not add a configurable filter list or change the built-in filter; the
  existing filter is additive and application filters continue to run.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `request-processing`: Spring MVC interceptors must apply to Struts-routed
  requests, and startup must report the effective mapping (INFO) or a disabled
  mapping (WARN).
- `spring-boot-starter`: the `ActionServlet` is a configuration facade and is not
  registered as a request-handling servlet; the built-in `RequestContextFilter`
  is additive and does not replace application filters.

## Impact

- `spring-struts1-core`: `StrutsHandlerMapping` interceptor bridge and startup
  diagnostics; tests in `StrutsHandlerMappingTest` and a new server-level
  interceptor test.
- `spring-struts1-starter`: auto-configuration tests for the single mapping bean,
  the facade registration, the filter coexistence, and INFO/WARN capture.
- Documentation: `docs/configuration.md` (interceptors, filter, facade) and
  `docs/MIGRATION.md` (interceptors now apply to action requests).
- No public API removal; `StrutsHandlerMapping` remains a standard
  `AbstractHandlerMapping` and applications can still set their own interceptors
  or override the mapping order.
- No behavior change for manual configurations without a
  `RequestMappingHandlerMapping`; the bridge is a no-op there.
