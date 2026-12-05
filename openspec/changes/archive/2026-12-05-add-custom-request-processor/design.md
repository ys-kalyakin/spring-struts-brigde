# Design

## Context

See `proposal.md` for motivation and the spec deltas for the behavior contract.

Current state that shapes the approach:

- `StrutsHandlerAdapter` owns the whole Struts request pipeline (multipart, content, no-cache, locale, form, populate, validate, action, forward, exception) in protected methods. Tests and possibly applications subclass it and call those methods directly.
- `ControllerConfigValidator` accepts only `org.apache.struts.action.RequestProcessor` and `org.apache.struts.tiles.TilesRequestProcessor`; any other `processorClass` fails startup. Validation runs in both configuration parse paths: `StrutsEngineRegistrar` (bean definition phase) and `ActionServlet.init` (runtime module configs).
- `StrutsInstanceResolver` already creates Spring-managed actions and forms: a user-registered bean wins, otherwise the context's autowire-capable bean factory creates the instance.
- `StrutsHandlerAdapter` is a Spring bean with the `ActionServlet` facade and the resolver. Spring MVC routes to it; `ModuleUtils` selects the module.
- Tiles forwarding is implemented through `DefinitionForwardResolver` beans consulted by `processForwardConfig`, so both accepted processor class names share the same built-in pipeline.

## Goals / Non-Goals

**Goals:**

- Make `<controller processorClass>` usable with a custom class per module.
- Keep the existing pipeline behavior byte-for-byte for modules using the built-in processor classes.
- Keep the existing protected pipeline methods available on `StrutsHandlerAdapter` so its subclasses and tests do not break.
- Give custom processors the complete lifecycle: Spring dependency injection, one instance per module, `init` before first request, `destroy` at shutdown.
- Keep configuration failures fail-fast at startup where class loading and type checks can detect them.

**Non-Goals:**

- Source or binary compatibility with classic `org.apache.struts.action.RequestProcessor` subclasses. The classic class is not ported; existing processors need a mechanical import/signature migration.
- The rest of the classic processor API (`processRoles`, `processPath`, internal module-relative forward helpers, commons-chain integration).
- Per-request processor instances or user-controlled singleton processor beans. Processors are engine-owned, one per module, like the classic contract.
- Changing the built-in default or Tiles processing semantics.

## Decisions

### D1: New base class `org.apache.struts.spring.RequestProcessor`

The extension API is a new public class in the engine's Spring namespace, not a port of `org.apache.struts.action.RequestProcessor`. It keeps the classic hook names and semantics where the engine already implements them.

Why: the engine implements only part of the classic processor surface. Reusing the classic FQCN would imply compatibility the engine cannot guarantee. A distinct class makes the migration contract explicit.

Alternative considered: port the classic class under its original name. Rejected because a partial implementation would fail existing subclasses in confusing ways and enlarge the change to the full classic API.

### D2: `StrutsHandlerAdapter` extends the new base class

The pipeline methods move from `StrutsHandlerAdapter` to `RequestProcessor`; the adapter inherits them. `RequestProcessor.process(...)` is the final orchestrator; the adapter keeps `supports`/`handle` and delegates to the processor selected for the request's module. For built-in processor classes the adapter uses itself, preserving current behavior and the existing protected-method surface.

Why: minimal API churn, existing tests and subclasses of `StrutsHandlerAdapter` keep compiling, and there is one pipeline implementation rather than a copy in a separate default class.

Alternative considered: a separate `DefaultRequestProcessor` plus a thin adapter. Rejected because it would either duplicate the pipeline or break the existing protected-method API/tests.

### D3: Hook contract

`process(HttpServletRequest, HttpServletResponse, ActionMapping)` is final and runs:

1. `processPreprocess` — boolean; `false` means the response is complete and the rest of the pipeline is skipped.
2. `processMultipart`, `processContent`, `processNoCache`, `processLocale` — as today.
3. `processActionForm`, `processPopulate`, `processValidate` — as today; `processValidate` returning `true` stops the pipeline.
4. `processActionPerform` — new hook for action execution; the action is resolved and the servlet attached before the hook, which returns the `ActionForward`.
5. `processForwardConfig` — as today, including `DefinitionForwardResolver` and redirect/dispatch handling.
6. Exceptions from any stage go through `processException`, which remains overridable.

`init(ActionServlet, ModuleConfig, ServletContext, StrutsInstanceResolver)` and `destroy()` are lifecycle hooks; defaults are no-ops apart from storing the collaborators. Hooks run concurrently for requests of the same module, so implementations must be stateless or thread-safe; this is documented.

Why: covers every stage the proposal promises without inventing new stages; keeps the current signatures so the move is mechanical.

Alternative considered: a small callback interface with only pre/post hooks. Rejected because it could not replace populate, validation, action execution, or exception handling, which is the migration need.

### D4: One Spring-managed instance per module

`StrutsInstanceResolver` gains `createRequestProcessor(Class<? extends RequestProcessor>)`: the application context's `AutowireCapableBeanFactory.createBean(clazz, AUTOWIRE_NO, false)` creates the instance, so annotation-based dependency injection and bean post-processors apply without requiring the user to register the processor as a bean. The engine calls `init` with the module's `ModuleConfig` before publishing the instance.

`StrutsHandlerAdapter` caches processors in a `ConcurrentHashMap` keyed by module prefix, with double-checked synchronization so concurrent first requests create and initialize exactly one instance. Built-in classes are not cached: they use the adapter itself. The adapter implements `DisposableBean` and calls `destroy()` on every custom processor at shutdown.

Why: matches classic per-module semantics; avoids a singleton bean shared by two modules with conflicting module configurations; keeps dependency injection available.

Alternatives considered:

- User bean lookup by type (the action/form pattern). Rejected: a singleton processor bean used by two modules would be initialized twice with different module configurations, and per-module lifecycle would be ambiguous.
- Register processor classes as prototype beans in `StrutsEngineRegistrar`. Rejected as unnecessary; `createBean` already applies injection and post-processors, and the registrar would need the same class validation a second time.

### D5: Startup validation in `ControllerConfigValidator`

The validator keeps the empty/default/Tiles fast path. For any other value it loads the class through the thread context class loader and checks assignability to `org.apache.struts.spring.RequestProcessor`. Failures name the property, the configured value, the module prefix, and the required superclass; class-not-found and wrong-type messages are distinct so the migration guide can describe both.

Validation stays in both parse paths, so the error occurs during context refresh rather than on the first request.

Why: preserves the project's fail-fast policy and gives the configured class a clear contract.

Alternatives considered:

- Defer all checks to first request. Rejected: a typo would produce a late runtime failure instead of a startup error.
- Reflective class-name check to avoid a `config` → `spring` package dependency. Rejected for clarity; the core is one Maven module and the dependency is one import.

### D6: Built-in Tiles behavior

Both `org.apache.struts.action.RequestProcessor` and `org.apache.struts.tiles.TilesRequestProcessor` select the built-in pipeline (the adapter itself). Tiles forward resolution remains in `processForwardConfig` via `DefinitionForwardResolver` beans, so a custom subclass automatically gets the same Tiles behavior.

## Risks / Trade-offs

- [Shared per-module processor is used concurrently] → Document that hooks must be thread-safe/stateless; the engine never mutates processor state after `init`.
- [Construction or dependency-injection failure of a custom processor surfaces on the first request, not at startup] → Startup validation catches class load/type errors; the first-use error is a clear `ServletException` naming the module and class. Lazy creation matches classic behavior and avoids instantiating user classes during the bean-definition phase.
- [Instances created with `createBean` are not in the bean registry, so `@PreDestroy` does not run] → The adapter's `DisposableBean` calls the processor's `destroy()` hook at shutdown; the guide documents `destroy()` as the cleanup point.
- [`ControllerConfigValidator` now imports the Spring package] → Accepted within the single core module; the alternative reflective check is less readable.
- [Old classic processor subclasses still fail to compile against the new base class] → The migration guide documents the mechanical port (import, hook signatures, removed classic-only APIs); the proposal explicitly scopes out full classic compatibility.

## Migration Plan

1. Ship the new base class, adapter delegation, resolver creation, and validator change together; applications using the built-in processors see no behavior change.
2. Applications that previously hit the unsupported-processor startup error must port their processor to `org.apache.struts.spring.RequestProcessor` and keep their `processorClass` value.
3. Update `docs/MIGRATION.md` and `docs/configuration.md` with a minimal custom-processor example and the hook/lifecycle contract.
4. Rollback is removing the change; applications with ported processors would then fail startup again, so the guide is the compatibility record.
