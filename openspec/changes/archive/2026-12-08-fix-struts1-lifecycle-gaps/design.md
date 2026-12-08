# Design

## Context

See `proposal.md` - Why. The current engine routes through `StrutsHandlerMapping` and executes `RequestProcessor.process`; `ActionConfig` exposes only the 1.3-era action attributes, `FormBeanConfig` has no reuse check, and the classic cancel/session-message behavior is absent. The reference implementation in `weblegacy/struts1` is the compatibility yardstick; the engine keeps Spring-managed actions/forms and must not regress the CVE-2016-1181 session-form serialization.

## Goals / Non-Goals

**Goals:**

- Restore the missing Struts 1 action lifecycle semantics with observable behavior matching the reference where safe.
- Keep every action instance Spring-processed (DI, bean post-processors) even when it is per-request.
- Fail startup instead of silently ignoring action configuration the engine cannot honor.
- Keep the existing session-form mutex window and multipart cleanup intact.

**Non-Goals:**

- Implementing the public dispatcher API (P2) or the classic `ActionServlet` request mode (P2).
- Changing form conversion semantics or the populate CVE defenses.
- Adding Spring-managed Dyna forms/Tiles controllers (future change).
- Supporting commons-chain commands or action-level `catalog`/`command`.

## Decisions

### 1. Role checks in the request pipeline

Add `processRoles(request, response, mapping)` to `org.apache.struts.spring.RequestProcessor` and call it after mapping selection, before form acquisition. The default implementation checks `mapping.getRoleNames()` and `request.isUserInRole`; on failure it sends 403 with the classic message and returns false, so populate/validate/execute never run. Spring Security's request wrapper implements `isUserInRole`, so this composes with Spring Security instead of duplicating it. Alternative: rely only on URL-based Spring Security rules; rejected because `<action roles>` is a documented Struts contract and would otherwise be silently ignored.

### 2. Unknown mapping fallback in the handler mapping

After `findActionConfig` returns null, scan the selected module's action configs for the first mapping with `getUnknown()`. Return that mapping to the adapter. This keeps the fallback in the routing layer, where the module is already selected, and leaves the existing "no mapping -> 404" behavior when no unknown mapping exists. The classic `RequestProcessor` compatibility class (P2) will reuse the same helper. Alternative: put the fallback in `RequestProcessor`; rejected because the Spring MVC handler mapping is the routing authority and a null handler cannot reach the processor.

### 3. Per-request actions from `singleton="false"`

Add `isSingleton()`/`setSingleton(boolean)` to `ActionConfig` (default true). `StrutsInstanceResolver.resolveAction` receives the mapping config: when `isSingleton()` is false it calls the autowire-capable bean factory's `createBean(clazz, AUTOWIRE_NO, false)` for every request; otherwise it keeps the existing type-to-bean lookup and singleton reuse. `createBean` still applies dependency injection and bean post-processors, so a per-request action is Spring-managed. The auto-registered action definition remains a lazy singleton for mappings that need it. If a user registered a singleton bean for a class that a non-singleton mapping also uses, the non-singleton mapping deliberately gets a fresh instance; the migration guide will state that the mapping flag wins. Alternative: register a separate prototype definition per non-singleton type; rejected because it complicates user-bean priority and bean names.

### 4. Safe cancel handling

In `processValidate`, check `Globals.CANCEL_KEY` before calling `form.validate`. If the mapping is `cancellable`, skip validation and continue to the action. If it is not, throw the new `InvalidCancelException`; the existing `process` exception path applies declarative exception handling and otherwise propagates. This restores classic behavior without reopening CVE-2006-1546: a cancel parameter never bypasses validation unless the mapping explicitly opts in. The security guide will be updated to describe the opt-in rule instead of the current "validation never short-circuits" statement.

### 5. Selective reset/populate with the reference event names

Add `reset`, `resetNames`, `populate`, `populateNames` to `ActionConfig`, defaulting to `PopulateEvent.ALL`; add the `PopulateEvent` constants. `RequestProcessor` computes the current event (cancel, forward, include, chain, ordinary request) using `RequestUtils.isRequestForwarded/Included/Chained` and applies the reference `all`/`none`/list logic before `form.reset` and `RequestUtils.populate`. `request` means an ordinary request that is neither forwarded nor included. The helpers are added to `RequestUtils` here because the lifecycle needs them; the remaining URL helpers stay in P2.

### 6. Session-cached messages and form reuse

Add `processCachedMessages` at the start of `process`: if a session exists, remove `Globals.MESSAGE_KEY`/`Globals.ERROR_KEY` when the stored `ActionMessages.isAccessed()` is true. Add `Action.saveMessages(HttpSession, ActionMessages)` so applications can produce that state. Add `FormBeanConfig.canReuse(ActionForm)` using the reference dynamic/`BeanValidatorForm`/assignable-class checks, and call it in `processActionForm` before reusing a session instance.

### 7. Hooks and fail-fast configuration validation

Add protected `processRoles`, `processActionCreate`, `processCachedMessages`, `processForward`, and `processInclude` hooks; refactor `process` to call them. `processForward`/`processInclude` return whether they handled the mapping's `forward`/`include`, preserving the existing transition order. Add an `ActionConfigValidator` invoked by both configuration entry points (`ActionServlet` and `StrutsEngineRegistrar`): action-level `catalog`/`command` other than the classic defaults fail startup, and a non-default `dispatcher` fails startup while no dispatcher implementation exists. The error names the property, value, action path, and module prefix. This mirrors the existing controller fail-fast policy.

## Risks / Trade-offs

- [Role enforcement may surprise applications that relied on Spring Security URL rules only] -> Document that `<action roles>` is now enforced; keep it additive and test with a Spring Security request wrapper.
- [Non-singleton actions bypass a user-registered singleton bean] -> Document that the mapping flag wins; add a test with a dependency-injected per-request action.
- [Startup validation rejects previously tolerated configs] -> Intentional fail-fast; add migration notes with the remediation (remove the chain settings or port the dispatcher in P2).
- [Populate event detection for `chain` is heuristic] -> Mirror the reference helpers and test forward/include/request cases; leave `chain` covered by the same helper contract.
- [Cancel handling changes validation flow] -> Only opt-in mappings skip validation; non-cancellable cancel is rejected; add security tests for both.

## Migration Plan

Existing configs without the new attributes keep current behavior. Configs with `roles` start enforcing them, configs with `singleton="false"` get per-request instances, and configs with action-level chain settings or a custom dispatcher fail startup with an actionable error. Rollback is configuration-only: remove the new attributes or restore the previous dependency version.

## Open Questions

None.
