# Proposal

## Why

An application that imports `StrutsEngineConfiguration` manually and also serves Spring MVC REST endpoints gets 404 for action requests. `StrutsHandlerMapping` inherits `Ordered.LOWEST_PRECEDENCE` from `AbstractHandlerMapping`, while Spring MVC's static resource handler is ordered at `Integer.MAX_VALUE - 1`; the resource handler therefore consumes `*.do` requests before the engine sees them. The starter hides the problem by raising the mapping to highest precedence in `StrutsBootConfigurer`, so manual and starter-based setups behave differently.

## What Changes

- Give `StrutsHandlerMapping` the highest precedence by default (and make `StrutsEngineConfiguration` rely on that default, or set it explicitly) so requests matching the configured servlet mapping reach the engine before Spring MVC resource/default-servlet handler mappings.
- Preserve routing for other Spring MVC endpoints: paths outside the Struts servlet mapping continue to be handled by REST controllers and resource handlers.
- Add regression tests for the coexistence case: one `DispatcherServlet` with a REST controller, a `/**` resource handler, and the engine; `/x.do` reaches the action, `/api/...` reaches the controller, and an unknown `.do` path still produces 404.
- Leave front-servlet registration out of scope: the core configuration does not create or map a `DispatcherServlet`; that remains the application's or the starter's responsibility.

## Capabilities

### New Capabilities

### Modified Capabilities

- `request-processing`: add the requirement that Struts routing wins over other Spring MVC handler mappings for paths selected by the configured servlet mapping, without taking over unrelated paths.

## Impact

- `spring-struts1-core`: `StrutsHandlerMapping` (default order), possibly `StrutsEngineConfiguration` (explicit bean configuration).
- Tests: a unit assertion for the mapping order and an integration test with a shared `DispatcherServlet`, REST controller, and resource handler.
- No public API removal; applications that want a different order can still call `setOrder`.
- The starter's explicit order assignment becomes redundant but remains harmless.
