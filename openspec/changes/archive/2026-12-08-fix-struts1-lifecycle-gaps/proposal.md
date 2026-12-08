# Proposal

## Why

The engine reproduces most of the Struts 1 request lifecycle, but several classic action semantics are silently missing: role checks, unknown mappings, non-singleton actions, cancel handling, action-level populate/reset, and session-cached messages. A migrated application can therefore lose authorization or behavior without any startup error.

## What Changes

- Enforce `<action roles="...">` with a 403 response when the authenticated user has none of the required roles.
- Fall back to a mapping with `unknown="true"` when no exact or wildcard action path matches.
- Honor `singleton="false"` by creating a fresh Spring-processed action instance per request instead of reusing the singleton bean.
- Honor `cancellable` and restore `InvalidCancelException` semantics without reopening CVE-2006-1546: only a mapping that explicitly declares `cancellable="true"` may skip validation on cancel; a cancel parameter on a non-cancellable mapping is rejected.
- Honor action-level `populate` and `reset` selectors so selective form population/reset works.
- Clear session-cached `Globals.MESSAGE_KEY` / `Globals.ERROR_KEY` messages after they have been accessed, and add the missing `Action.saveMessages(HttpSession, ActionMessages)` API used by that flow.
- Add the `InvalidCancelException` and `PopulateEvent` public types required by the restored cancel and selective-populate behavior.
- Use `FormBeanConfig.canReuse` when reusing a session-scoped form, and expose the method on the public API.
- Add the missing request-processor hooks needed to port classic processors: role authorization, action creation, cached-message cleanup, mapping forward/include stages.
- Parse the affected `<action>` attributes; fail startup for action-level commons-chain settings (`catalog`/`command`) and for a non-default `dispatcher` class while no dispatcher implementation is available, instead of silently ignoring them.
- Document the new behavior and the remaining deliberate deviations in the migration guide.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `request-processing`: role authorization, unknown mapping fallback, action instance scope, cancel handling, session-cached messages, action-level populate/reset, and the new lifecycle hooks.
- `struts-config-parsing`: parse and validate the `<action>` attributes that drive the lifecycle behavior.
- `spring-bean-integration`: action scope follows the mapping's `singleton` flag while still going through Spring.

## Impact

- `spring-struts1-core`: `RequestProcessor`, `StrutsHandlerMapping`, `StrutsInstanceResolver`, `ActionConfig`, `FormBeanConfig`, `Action`, `ActionMessages`.
- `spring-struts1-starter`: startup validation and property tests.
- `spring-struts1-apps`: cancel/role/unknown-mapping integration coverage.
- Documentation: `docs/MIGRATION.md`, `docs/security.md`.
- No new dependencies.
