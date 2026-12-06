# Proposal

## Why

Legacy Struts 1 applications commonly return `org.apache.struts.action.ActionRedirect` from `execute` to build a redirect with runtime parameters. The engine has no such class, so this source does not compile after migration, and the runtime-parameter part of the redirect contract is unavailable.

## What Changes

- Add `org.apache.struts.action.ActionRedirect`, ported from the weblegacy 1.5.x reference: the constructors (default, path, name/path/module, copy from `ForwardConfig`), `addParameter` with single, repeated and `String[]` values, `setAnchor`, `getOriginalPath`, `getParameterString`, `getAnchorString` and `getPath`, always forcing `redirect=true`.
- Add `RequestUtils.populate(ActionRedirect, HttpServletRequest)` to copy the request parameters into a redirect, matching the reference API.
- Keep the existing `redirect="true"` execution path in the request processor; the class adds parameters in `getPath()`, so no request-lifecycle change is needed.
- Cover encoding, an existing query string, repeated parameter names, anchors and copying from an `ForwardConfig` with unit tests.

Multiple message-resources bundles are explicitly out of scope for this change and deferred to a separate one.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `request-processing`: redirect forwards gain runtime parameters through `ActionRedirect`, with URL encoding, anchors and request-parameter copying.

## Impact

- `spring-struts1-core`: new `org.apache.struts.action.ActionRedirect`; new `RequestUtils.populate` overload; unit tests in the same module.
- Public API: an additive, source-compatible class and method; no configuration or behavior change for existing forwards.
- No dependency or documentation changes are required.
