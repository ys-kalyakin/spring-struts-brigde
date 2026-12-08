# Design

## Context

See `proposal.md` — Why. The current tree already applies the configured mapping
in Boot mode: `StrutsBootConfigurer` reads
`spring.struts1.mapping.url-pattern` and calls `setServletMapping`. Manual
`@Import(StrutsEngineConfiguration.class)` does not, so it stays on the `*.do`
default. `StrutsHandlerMapping` already logs INFO on successful initialization
and WARN for a null mapping, but an unmatched action path is DEBUG only.
`Struts1Properties` has no request-processor property; `processorClass` is
XML-only. A custom processor created by `createBean` receives `ServletContext`
through `ServletContextAware` and again through `init(...)` before the first
request.

## Goals / Non-Goals

**Goals:**

- Make manual and starter configurations resolve the same servlet-mapping
  property.
- Make the first unmatched action path visible in production logs without
  flooding logs on every 404.
- Let Boot applications set a default request processor without editing every
  module XML, while explicit module values still win.
- Report which front servlet serves the Struts patterns at startup.
- Document and test the custom-processor `ServletContext` lifecycle.

**Non-Goals:**

- Changing `StrutsHandlerAdapter.handle` to return a `ModelAndView`; the `null`
  contract is valid and interceptors already run.
- Changing fall-through for unmatched `.do` paths; serving a static `x.do` when
  no action `/x` exists remains intentional.
- Adding a configurable filter list, per-module processor properties, or a new
  public processor API.
- Reworking definition-forward resolution; it already resolves resolver beans
  lazily for custom processors.

## Decisions

### 1. Resolve the mapping property in `StrutsEngineConfiguration`

`strutsHandlerMapping(ActionServlet, Environment)` reads
`spring.struts1.mapping.url-pattern`, takes the first comma-separated pattern,
and calls `setServletMapping` when the value is present. Without the property,
the mapping keeps its `*.do` default. The starter keeps its existing assignment
in `StrutsBootConfigurer`; it sets the same value and remains harmless.

Why this over reading `Globals.SERVLET_KEY` or the servlet registration: the
property is the documented contract, is available in any Spring context through
`Environment`, and does not depend on container registration timing. The
previous change declared manual property synchronization a non-goal; this
change deliberately reverses that for manual mode because the v0.1.1 review
shows the default-only behavior is the remaining trap.

A blank or malformed property value is passed to `setServletMapping` and keeps
the existing startup failure with the unsupported value; no silent fallback.

### 2. Warn once per handler mapping for an unmatched action

`StrutsHandlerMapping` keeps an `AtomicBoolean` for the first
path-matches-mapping-but-no-action case. On the first miss it logs WARN with the
request path and the servlet mapping; subsequent misses keep the existing
DEBUG routing line. Warnings on every miss would be noisy for normal 404
traffic and would drown the first actionable message.

The condition is specifically `stripMapping(path) != null && config == null`.
A path outside the servlet mapping is normal coexistence traffic and stays
DEBUG.

### 3. Apply a default request processor in `ActionServlet`

Add `spring.struts1.request-processor` to `Struts1Properties` and pass it to a
new `ActionServlet.setDefaultProcessorClass` hook from `StrutsBootConfigurer`
before the facade initializes. In `initModuleConfig`, after parsing a module and
before validation/freezing, apply the default only when the module's
`processorClass` is the classic default or empty. A module that declares a
custom class, including `TilesRequestProcessor`, keeps it.

The global default is the smallest useful shape: one property covers Boot
applications that do not want to edit every module. Per-module properties and
merging into existing XML are deferred. The default class is validated by the
existing controller validator, so a class that does not extend the engine's
`RequestProcessor` fails startup with the existing actionable message.

### 4. Log the front servlet at startup

`Struts1AutoConfiguration` gets a logger and logs the servlet name and the
property patterns when `dispatcherServletRegistration` is created. This names
the actual servlet that owns `.do`, complementing the handler-mapping INFO from
the previous change.

### 5. Document and test the custom-processor `ServletContext` lifecycle

No production change for the lifecycle itself: Spring's
`ApplicationContextAwareProcessor` calls `ServletContextAware.setServletContext`
during `createBean` in a web context, and `StrutsHandlerAdapter.createProcessor`
calls `init(..., servletContext, ...)` before the first request. Add a
regression test where a custom processor captures `servletContext` in
`@PostConstruct`; if it is null, the test fails and the bridge must set it
before post-processing. Document that `ServletContextAware` is the supported
pre-init path and `init` is the invariant before requests.

## Risks / Trade-offs

- [Core now knows the starter property name] → The property is already the
  documented public contract; the default preserves existing manual behavior,
  and the starter keeps writing the same value. No new dependency is added.
- [Manual and starter both set the mapping] → Same value, idempotent; the
  starter assignment can be removed later if desired.
- [First-miss WARN only] → Later misconfigurations stay DEBUG. This is
  deliberate to avoid log flooding; the first warning names the path and
  mapping, which is enough to locate the config.
- [Explicit classic-default `processorClass` in XML is treated as unset] → The
  property is a default; an application that intentionally wants the classic
  default can set the property to it or omit the property.
- [Custom processor property class must extend the engine base type] → Startup
  validation fails with the existing message naming class, module, and required
  superclass.
- [`ServletContextAware` is web-context-dependent] → In non-web contexts the
  `init` call still sets the context before requests; the constructor and
  `@PostConstruct` are documented as pre-init and outside that guarantee.

## Migration Plan

No data or API migration. The property is optional; existing configurations
keep `*.do` and XML `processorClass` values. Rollback is a revert of the three
small production touches; the tests and docs are independent.

## Open Questions

None that change the approach. Whether to retire the starter's duplicate
mapping assignment can be decided during implementation without affecting the
specs.
