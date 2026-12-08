# Proposal

## Why

The Spring audit found engine wiring that reached outside its own beans, lost application message-source parents, bypassed Boot MVC settings, duplicated Boot registrations, and registered the Tiles resolver as a raw singleton. These are not Struts compatibility requirements; they are Spring integration defects.

## What Changes

- Restrict the Boot configurer to engine beans: application `ServletConfigAware` beans are never reconfigured.
- Let the starter's filter and listener registrations win; the initializer only registers them as a manual-mode fallback.
- Append the Struts `MessageSource` to an existing parent chain instead of skipping it.
- Make `StrutsHandlerAdapter` delegate to a separate built-in `RequestProcessor` instead of extending it.
- Share the injected `StrutsInstanceResolver` with `ActionServlet` and apply `spring.struts1.request-processor` in manual imports too.
- Apply Boot `spring.mvc.*` settings to the front `DispatcherServlet`.
- Register the Tiles definition resolver as a bean definition and let a user resolver win.
- Replace bean-name Boot detection with a marker type.
- Delete the unused `DefaultServletInitializer`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `spring-bean-integration`: engine configuration stops mutating application beans and uses one shared resolver.
- `spring-boot-starter`: the front servlet honors Boot MVC properties and Boot registrations take precedence.
- `message-resources`: the Struts source joins an existing message-source parent chain.
- `struts-tiles`: the definition resolver is a bean and a user resolver wins without duplication.

## Impact

- `spring-struts1-core`: `ActionServlet`, `StrutsEngineConfiguration`, `StrutsEngineInitializer`, `StrutsEngineRegistrar`, `StrutsHandlerAdapter`, `StrutsBootMode`.
- `spring-struts1-starter`: `Struts1AutoConfiguration`, `StrutsBootConfigurer`; removal of `DefaultServletInitializer`.
- `spring-struts1-tiles`: `TilesPlugin`.
- Tests and docs comments only; no new runtime dependencies.
