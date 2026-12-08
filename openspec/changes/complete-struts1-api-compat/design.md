# Design

## Context

See `proposal.md` - Why. The engine already implements the request lifecycle and most tag libraries, but the public `org.apache.struts.*` surface is incomplete: `Action` lacks its convenience methods, `ActionServlet` lacks request handling, `ActionMessages` lacks copy constructors, and several reference classes are absent. The reference implementation in `weblegacy/struts1` is the compatibility yardstick; the engine must keep its Spring-managed Boot mode while adding a classic path.

## Goals / Non-Goals

**Goals:**

- Make existing Struts 1 application code compile against the published artifacts for the completed API subset.
- Make the completed methods behave like the reference, not just exist as stubs.
- Support a classic `web.xml` deployment through the same engine lifecycle.
- Keep Boot mode behavior unchanged.

**Non-Goals:**

- Porting commons-chain (`org.apache.struts.chain.*`) or the dispatcher API; a non-default `dispatcher` remains a startup error from the lifecycle change.
- Porting `strutsel`, scripting, JSF/Faces, or Tiles 2.
- Adding Spring dependency injection to classic mode; classic mode uses direct instantiation like the reference.
- Changing form conversion, multipart, or session-form concurrency semantics.

## Decisions

### 1. Port the pure API classes directly

`ImageButtonBean`, `Constants`, `ConfigHelper`, `ConfigHelperInterface`, `ModuleConfigPostProcessor`, `ServletContextWriter`, `ForwardingActionForward`, `RedirectingActionForward`, `RequestActionMapping`, and `SessionActionMapping` are ported from the reference with their public signatures. They are plain Java classes with no Spring dependency, so existing code compiles and their reference behavior is preserved. `ConfigHelper` resolves resources through the engine's `ModuleUtils` and servlet context, as the reference does.

Alternative: generate stubs that throw. Rejected because the compatibility claim is about behavior, and most of these classes are small and already available in the reference.

### 2. Action and message convenience methods

`Action` gains `addErrors`, `addMessages`, `generateToken`, `getErrors`, `getMessages`, `setLocale`, `LOGIN`, and the non-abstract `execute(ServletRequest, ServletResponse)` overload. `addErrors`/`addMessages` merge into the existing request attribute instead of overwriting; `getErrors`/`getMessages` return the existing collection or a new one; `generateToken` uses `TokenProcessor`; `setLocale` stores the locale under `Globals.LOCALE_KEY`. The class becomes concrete, with `execute(HttpServletRequest, ...)` returning null by default like the reference.

`ActionMessages` and `ActionErrors` gain copy constructors and the protected `ActionMessageItem` surface. The copy preserves property keys, order, and accessed state.

### 3. RequestUtils URL helpers

`absoluteURL`, `actionURL`, `printableURL`, and `serverURL` are ported from the reference. The request-state helpers (`isRequestForwarded`, `isRequestIncluded`, `isRequestChained`) already arrive with the lifecycle change and are reused by the populate selectors. `actionURL` uses the configured servlet mapping exposed under `Globals.SERVLET_KEY` and the module prefix, matching the tag URL builder.

### 4. Configuration and utility completion

`ActionConfig` and `ForwardConfig` gain the chain `catalog`/`command` properties (exposed but still rejected at startup for non-default values), `ActionConfig` exposes `singleton`, `populate`, and `reset` from the lifecycle change, `FormBeanConfig` gains `getDynamic`, `isRestricted`, `setRestricted`, and `removeFormPropertyConfig`, `ModuleConfig` gains `setPrefix`, `PropertyMessageResources` gains `loadLocale`/`setMode`, and `Globals` gains the missing constants. `PopulateEvent` and `InvalidCancelException` arrive with the lifecycle change.

### 5. Shared request-processor registry

Extract the per-module processor creation/caching from `StrutsHandlerAdapter` into a `RequestProcessorRegistry` used by both the adapter and `ActionServlet`. The registry creates the built-in engine processor or a configured custom processor, initializes it once per module, and destroys it at shutdown. `ActionServlet.getRequestProcessor(ModuleConfig)` reads from the registry. This keeps Boot and classic mode on one lifecycle implementation.

`StrutsInstanceResolver` gains a no-application-context fallback: actions, forms, and processors are created through `RequestUtils.applicationInstance` when no Spring context exists. Classic mode therefore works without Spring DI, while Boot mode keeps the existing Spring resolution.

### 6. Classic ActionServlet mode

`ActionServlet.initServlet` resolves its servlet mapping from `ServletContext.getServletRegistration(getServletName()).getMappings()` and stores the first pattern; `*.do` remains the fallback. `process(request, response)` selects the module, finds the action mapping (including the unknown fallback from the lifecycle change), sets the classic request attributes (`Globals.MODULE_KEY`, `Globals.MAPPING_KEY`, message resources), and delegates to the module processor. `doGet` and `doPost` call `process`. The Boot starter keeps the facade unmapped, so Boot mode is unaffected.

`ActionServlet` gains the classic protected hooks (`initOther`, `initServlet`, `initModuleConfigFactory`, `initModuleFormBeans`, `initModuleForwards`, `initModuleExceptionConfigs`, `initModuleActions`, `initModulePrefixes`, `destroyModules`, `destroyConfigDigester`, `addServletMapping`, `splitAndResolvePaths`). The hooks are called around the existing parse/extension/freeze sequence; defaults preserve current behavior. A `PlugIn` implementing `ModuleConfigPostProcessor` is invoked at the reference points before and after module initialization.

### 7. Classic RequestProcessor type

`org.apache.struts.action.RequestProcessor` is a compatibility subclass of `org.apache.struts.spring.RequestProcessor`. It overrides the engine hooks to call the classic protected methods that share a signature (`processRoles`, `processActionCreate`, `processCachedMessages`, `processForward`, `processInclude`) and exposes `process(request, response)` as a convenience that resolves the mapping and delegates to the engine pipeline. `ControllerConfigValidator` accepts the classic type and its subclasses. Hooks whose classic signatures cannot be mapped without changing the engine contract remain documented limitations rather than silent no-ops.

### 8. Tiles compatibility classes

`TilesRequestProcessor` extends the classic `RequestProcessor` and marks the module for the built-in Tiles forward behavior; the existing `TilesPlugin` already selects it by class name. `RedeployableActionServlet` extends `ActionServlet` and keeps the reference redeploy entry point, delegating reload to the Tiles definitions factory. `TilesPreProcessor` remains out of scope because it depends on commons-chain.

### 9. Compile-compatibility fixture

Add a test fixture source that imports and uses the completed API (action convenience methods, copy constructors, URL helpers, custom servlet/processor subclasses, image button, config helper, Tiles classes). `mvn test-compile` proves source compatibility; behavior tests cover the new methods.

## Risks / Trade-offs

- [Classic mode has no Spring DI] -> Document that classic mode uses direct instantiation; Boot mode keeps DI; classic users can still register custom processors/plugins by class.
- [ActionServlet mapping discovery can be ambiguous] -> Use the first registration mapping and document it; multiple mappings are supported by the engine handler mapping, not by the classic facade.
- [Classic RequestProcessor hook signatures differ] -> Support the shared-signature hooks and list the rest as documented limitations; do not create silent no-ops.
- [Porting ConfigHelper/ModuleConfigPostProcessor touches legacy behavior] -> Keep the reference implementations and add focused tests for the paths the engine uses.
- [RedeployableActionServlet reload behavior depends on Tiles internals] -> Delegate to the existing definitions factory and document the supported reload path.

## Migration Plan

The API additions are source-compatible. Classic `web.xml` mode becomes available; Boot applications keep the facade and need no change. `dispatcher` and commons-chain configs still fail startup with the lifecycle change's actionable error. Rollback is dependency-only.

## Open Questions

None.
