# Design

## Context

See `proposal.md` - Why. The audit found several Spring integration points where the engine acted on more objects than it owns or bypassed Boot/Spring facilities. The Struts lifecycle and classic compatibility surface stay unchanged except for the explicit items below.

## Goals / Non-Goals

**Goals:**

- Keep engine configuration inside engine-owned beans.
- Use Spring Boot registration beans and MVC properties where the starter is active.
- Make the Tiles resolver a normal Spring bean and let a user definition win.
- Keep the classic and manual-import paths working as fallbacks.

**Non-Goals:**

- Changing Struts request lifecycle behavior.
- Removing the classic `ActionServlet` compatibility mode.
- Reworking the Struts configuration model or tag libraries.

## Decisions

### 1. Restrict the Boot configurer
`StrutsBootConfigurer` only injects `EnvironmentServletConfig` into the engine registrar and initializer. A marker check on engine-owned types prevents it from touching application `ServletConfigAware` beans. Alternative: filter by bean name; rejected because names are user-controlled.

### 2. Boot registrations win
`StrutsEngineInitializer` checks for the starter's `springRequestContext` and `strutsFormMutexListener` beans before its late `ServletContext` registration. The late path remains for manual imports and classic deployments where the starter is absent.

### 3. Message source chain
When the application `MessageSource` already has a parent, the configurer wraps the existing parent and the Struts source in `StrutsMessageSource`. When there is no parent, the Struts source is the parent directly. This preserves existing application lookups and adds Struts keys.

### 4. Handler adapter composition
`StrutsHandlerAdapter` is an MVC adapter, not a processor. It owns a built-in `RequestProcessor` collaborator and delegates module processing to `RequestProcessorRegistry`. The adapter no longer inherits processor state.

### 5. Shared resolver and manual property binding
`StrutsEngineConfiguration` injects the `StrutsInstanceResolver` bean into `ActionServlet` and applies `spring.struts1.request-processor` for manual imports. The Boot configurer no longer needs to mutate the servlet. The servlet creates a fallback resolver only when none is supplied.

### 6. Boot MVC properties
The starter's `DispatcherServlet` bean receives `WebMvcProperties` and applies dispatch-options, dispatch-trace, request-detail logging, and handled-event publishing, matching Boot's own dispatcher configuration.

### 7. Tiles resolver as a bean
`TilesPlugin` checks for any existing `DefinitionForwardResolver` first. If none exists, it registers a bean definition when the bean factory supports definitions; otherwise it falls back to `registerSingleton`. This gives user definitions priority and keeps the resolver in the bean lifecycle.

### 8. Boot marker
A core marker interface `StrutsBootMode`, implemented by the starter configurer, replaces the bean-name `strutsBootConfigurer` check in the registrar. Alternative: a property flag; rejected because it adds configuration that the context graph already expresses.

## Risks / Trade-offs

- [Classic `ActionServlet` fallback creates its own resolver] -> Only when no resolver was injected; the Spring-managed path always shares the bean.
- [User Tiles resolver replaces the built-in Tiles resolver] -> Intentional override; the user resolver must handle definition forwards.
- [Handler adapter is no longer a `RequestProcessor`] -> Internal API change; code that relied on the adapter as a processor must use `RequestProcessor` directly.

## Migration Plan

No configuration change is required. Existing applications get the Spring-idiomatic wiring automatically. A user-defined Tiles `DefinitionForwardResolver` now suppresses the built-in one; remove the custom bean if the built-in Tiles behavior is desired.

## Open Questions

None.
