# Proposal

## Why

Legacy Struts 1 applications commonly customize `RequestProcessor` for cross-cutting lifecycle logic (authentication, audit, request preparation, output post-processing). The engine currently rejects every custom `processorClass` at startup and offers only filters, Spring MVC interceptors, or action-level code as workarounds — none of which can hook the populate/validate/execute/forward pipeline. This blocks migrations and makes a whole class of applications unsupported.

## What Changes

- Add a public Spring-native `org.apache.struts.spring.RequestProcessor` base class: the engine's analog of the classic request processor, with documented protected hooks for every pipeline stage (`processPreprocess`, `processMultipart`, `processContent`, `processNoCache`, `processLocale`, `processActionForm`, `processPopulate`, `processValidate`, `processActionPerform`, `processForwardConfig`, `processException`) plus `init`/`destroy` lifecycle.
- Move the current request pipeline from `StrutsHandlerAdapter` into this base class; the adapter becomes a thin Spring MVC delegate that selects the processor of the request's module.
- Accept a custom `processorClass` in `<controller>` per module when it extends the new base class. The classic default and `TilesRequestProcessor` values keep the built-in behavior.
- Create exactly one processor instance per module through Spring, with dependency injection; initialize it on first use and destroy it at shutdown.
- Validate the configured class at startup: a class that cannot be loaded or does not extend the new base class fails startup with an error naming the property, the value, the module prefix, and the required superclass.
- Update the migration guide and configuration documentation: custom request processors are now supported; porting a classic processor to the new base class is documented as the remediation path.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `request-processing`: add the per-module custom request processor extension point, its hook/lifecycle contract, and the built-in fallback behavior.
- `struts-config-parsing`: replace "custom processor class fails startup" with validation that accepts subclasses of the engine's request processor and rejects only unloadable or incompatible classes.
- `app-migration`: the functional limitations section no longer lists custom request processors as unimplemented; the migration guide documents porting them to the engine's base class.

## Impact

- Core API: new public `org.apache.struts.spring.RequestProcessor`; `StrutsHandlerAdapter` changes from pipeline owner to delegate; existing protected methods remain available through the new base class.
- Configuration: `<controller processorClass>` becomes usable with custom classes; default and Tiles values are unchanged.
- Startup behavior: previously rejected custom processors now start if they extend the new base class; invalid classes still fail startup with a clearer message.
- Code: `ControllerConfigValidator`, `StrutsInstanceResolver` (Spring-managed processor creation), `StrutsHandlerAdapter`, tests, `docs/MIGRATION.md`, `docs/configuration.md`.
- No dependency changes; no breaking change for applications using the built-in processors.
