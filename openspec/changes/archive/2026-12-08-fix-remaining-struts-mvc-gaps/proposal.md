# Proposal

## Why

The remaining findings from the v0.1.1 bridge review are configuration and
diagnostics gaps, not routing defects: manual configurations still ignore
`spring.struts1.mapping.url-pattern`; Boot users cannot set a default request
processor without editing every module's XML; and an action path that matches
the servlet mapping but has no action mapping is visible only at DEBUG level.
The interceptor contract, the `null` `ModelAndView` behavior, the single
dispatcher registration, and definition-forward resolution are already
verified and need no production change.

## What Changes

- **Manual mapping configuration**: `StrutsEngineConfiguration` SHALL read the
  first pattern from `spring.struts1.mapping.url-pattern` (default `*.do`) and
  apply it to the handler mapping, so manual imports and the starter behave the
  same. The starter's existing assignment remains compatible.
- **Action-miss diagnostics**: `StrutsHandlerMapping` SHALL log a WARN once per
  handler mapping when a request matches the configured servlet mapping but no
  action mapping exists, including the path and mapping; later misses stay at
  DEBUG.
- **Default request processor property**: add
  `spring.struts1.request-processor` to the starter. It SHALL apply to modules
  whose `processorClass` is not explicitly customized in `struts-config.xml`;
  an explicit module value SHALL win.
- **Front-servlet diagnostics**: the starter SHALL log the registered front
  servlet name and its Struts URL patterns at INFO during startup.
- **Documentation and regression coverage**: document manual mapping
  configuration and the custom-processor `ServletContext` lifecycle
  (`ServletContextAware` during creation, `init(...)` before the first
  request); add tests for the property, the XML override, the one-time WARN,
  the startup INFO, and early `ServletContext` access.

Out of scope: changing `StrutsHandlerAdapter` to return `ModelAndView` (the
`null` contract is valid); changing the intentional fall-through of unmatched
`.do` paths to other Spring MVC mappings; adding a configurable filter list;
per-module processor properties; changing definition-forward resolution, which
already reads resolver beans lazily.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `request-processing`: manual configuration resolves its servlet mapping from
  the shared property, and an unmatched action path logs a one-time WARN.
- `spring-boot-starter`: the starter exposes a default request processor
  property and reports the front servlet and its patterns at startup.

## Impact

- `spring-struts1-core`: `StrutsEngineConfiguration` (environment-based mapping),
  `StrutsHandlerMapping` (one-time WARN); tests for both.
- `spring-struts1-starter`: `Struts1Properties` (`request-processor`),
  `StrutsBootConfigurer` (apply the default), `ActionServlet`
  (`defaultProcessorClass` hook), `Struts1AutoConfiguration` (front-servlet
  INFO); tests for property precedence and diagnostics.
- Documentation: `docs/configuration.md` and `docs/MIGRATION.md`.
- No breaking changes: the default remains `*.do`, the property is optional,
  and explicit module XML values keep priority.
