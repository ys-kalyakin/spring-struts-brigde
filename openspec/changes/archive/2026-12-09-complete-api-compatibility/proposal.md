# Proposal

## Why

The project claims a drop-in replacement for weblegacy/struts1 1.5.x, but that claim is checked by hand and has already drifted. A class-level comparison with the reference found missing public types (`org.apache.struts.Constants`, `DownloadAction`, `LocaleAction`, `SwitchAction`), missing public or protected members (`RequestUtils.applicationClass(String, ClassLoader)`, `ActionServlet.initConfigDigester`, `ActionServlet.splitAndResolvePaths`), and an unimplemented reference behavior (`struts.url.caseSensitive`). The README and the API compatibility spec list `Constants` although the published artifact does not contain it. Adding more test applications cannot find this class of defect, because the ported applications do not use those symbols. An automated comparison against the published reference artifacts is needed to make compatibility measurable and to prevent future drift.

## What Changes

- Add `org.apache.struts.Constants` with `STRUTS_URL_CASESENSITIVE` and implement the reference behavior: setting the property to `false` makes action-path lookup case-insensitive.
- Add the reference `RequestUtils.applicationClass(String, ClassLoader)` overload and use the context class loader, with the reference fallback chain, instead of loading through the caller's class loader.
- Add the classic `ActionServlet` protected hooks `initConfigDigester()` and `splitAndResolvePaths(String)`, retain and clear the digester through the existing lifecycle hooks, and route the existing parsing through them. `initChain()` remains absent because commons-chain is intentionally out of scope.
- Port the missing `org.apache.struts.extras.actions` types: `DownloadAction` (with `StreamInfo`, `FileStreamInfo` and `ResourceStreamInfo`), `LocaleAction`, and `SwitchAction`.
- Add an automated reference API comparison to the build: `japicmp` compares the core, taglib and tiles artifacts against the weblegacy 1.5.0-RC2 artifacts, and the core artifact against `struts-extras`; binary incompatibilities fail `verify`. Intentional exclusions (`org.apache.struts.chain.*`, `org.apache.struts.dispatcher.*`, `TilesPreProcessor`) are declared in one place.
- Publish a compatibility coverage matrix in the migration guide: reference area, bridge status, and the test or report that proves it. Update the README API surface so it no longer claims more than the artifacts provide.
- Upload the API comparison reports as a CI artifact, alongside the existing static analysis reports.

Out of scope: the `initChain`/commons-chain surface, the dispatcher API, `strutsel`, Faces, scripting, Tiles 2, and `TilesPreProcessor`; new conformance applications for Tiles and classic deployment; porting the upstream test suites.

## Capabilities

### New Capabilities

- `api-compatibility-verification`: automated comparison of the published reference API against the bridge artifacts, the fail-on-incompatibility gate, the documented exclusion policy, the produced reports, and the published coverage matrix.

### Modified Capabilities

- `struts1-api-compatibility`: new reference types and members (`Constants`, the extras actions, the `applicationClass` overload, the `ActionServlet` hooks) and the `struts.url.caseSensitive` behavior.
- `ci-pipeline`: the run saves the API compatibility reports together with the existing static analysis reports.

## Impact

- `spring-struts1-core`: new `Constants` class, `ModuleConfigImpl`, `RequestUtils`, `ActionServlet`, `StrutsConfigParser`, and three extras actions; new unit tests.
- Build: new build-time `japicmp` plugin configuration and the weblegacy reference artifacts (Central, `1.5.0-RC2`); no new runtime dependency.
- Documentation: `docs/MIGRATION.md` gains the coverage matrix and the intentional exclusions; `README.md` is corrected.
- CI: the verification job uploads the API comparison reports.
- No application code, JSP, or `struts-config.xml` changes.
