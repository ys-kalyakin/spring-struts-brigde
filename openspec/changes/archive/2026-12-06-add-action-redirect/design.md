# Design

## Context

`ActionForward` and `ForwardConfig` already carry `path`, `module` and `redirect`; `RequestProcessor.processForwardConfig` already executes a `redirect=true` forward through `response.sendRedirect`. Redirect paths are not parameterized, and `org.apache.struts.action.ActionRedirect` is absent. The compatibility reference is `/home/helloween/projects/struts1-reference` (weblegacy 1.5.x). See `proposal.md - Why`.

## Goals / Non-Goals

**Goals:**

- Source- and behavior-compatible `ActionRedirect` API for migrated applications.
- Runtime parameters, repeated values, anchors and request-parameter copying with the reference encoding.
- No change to the existing redirect/dispatch lifecycle.

**Non-Goals:**

- Multiple message-resources bundles (deferred to a separate change).
- Changing static `redirect="true"` forward behavior.
- New configuration, dependencies or documentation.

## Decisions

### D1. Port the reference class instead of wrapping a URI builder

Port `ActionRedirect` from weblegacy 1.5.x with the same constructors, `addParameter`, `setAnchor`, `getOriginalPath`, `getParameterString`, `getAnchorString`, `getPath` and `toString`. A new abstraction would have to reproduce the reference's observable path format, including `URLEncoder` encoding, and would add code without benefit.

### D2. Encode parameters when they are added

Match the reference: `addParameter` applies `ResponseUtils.encodeURL` immediately and stores a `String` or `String[]` per name; `setAnchor` encodes the anchor. Building at `getPath()` time keeps the parameter map usable and the path current. The `String[]` representation preserves repeated names without a new collection type.

### D3. Build the query string in `getPath()` and reuse the existing redirect path

`getPath()` appends `?` or `&` depending on the original path, then the encoded parameters and the optional `#anchor`. The existing `RequestProcessor` already reads `forward.getPath()` and sends the redirect, so no lifecycle change is required; adding parameters at that point also covers paths that already contain a query string. `forwardURL` likewise calls `getPath()` once, so module-prefix expansion keeps working. No caching: parameters may be added after construction.

### D4. Copy an existing forward in the `ForwardConfig` constructor

The constructor copies name, path and module, forces `redirect=true`, and inherits arbitrary properties through `BaseConfig.inheritProperties`, matching the reference and preserving custom forward properties. The original path is exposed separately through `getOriginalPath()` so callers can distinguish it from the parameterized path.

### D5. Add the request-populate overload

Add `RequestUtils.populate(ActionRedirect, HttpServletRequest)` that iterates `getParameterNames()` and adds each name with `getParameterValues()`. This is a small reference API method and avoids every migrated action writing the same loop.

### D6. Build `getPath()` safely for nullable anchors

`setAnchor(null)` SHALL leave the anchor unset rather than fail; the reference documents passing `null` as valid. Encoding remains `ResponseUtils.encodeURL` (UTF-8, form encoding), so spaces become `+`, matching the reference.

## Risks / Trade-offs

- **Parameter order is not contractual** → the reference stores parameters in a `HashMap`; tests assert presence and separators, not a fixed order across distinct names.
- **Callers may pass pre-encoded values** → encoding at `addParameter` would double-encode them; this is the reference behavior, so it is kept for compatibility.
- **`getPath()` is called more than once per request** → the string is rebuilt each time (no cache); acceptable for action-scoped forwards and avoids stale results.
- **A `ForwardConfig` copy inherits arbitrary properties** → `BaseConfig.inheritProperties` only fills missing keys, so explicitly set values on the new redirect win.

## Migration Plan

Additive API only: no configuration or runtime migration. Rollback is a commit revert; existing forwards are unaffected because they never instantiate the new class.

## Open Questions

None.
