# Design

## Context

See `proposal.md` - Why. The current build verifies behavior through unit and integration tests, but it has no reference-derived API check. The public API was completed by hand in an earlier change, and that audit has drifted: `Constants` is claimed but absent, three extras actions are missing, and two protected `ActionServlet` hooks named in the earlier design were never implemented. The reference artifacts are published on Maven Central under `io.github.weblegacy` at `1.5.0-RC2`, so the comparison can use released jars rather than a local clone.

The engine already hosts the reference extras actions in `spring-struts1-core` (`org.apache.struts.extras.actions`), and `StrutsConfigParser` owns the Digester configuration. Those existing structures shape the approach.

## Goals / Non-Goals

**Goals:**

- Make every in-scope reference class and member either present in the bridge or covered by one documented, justified exclusion.
- Make the comparison part of `./mvnw verify` so drift is caught before release.
- Preserve the existing Boot-mode resource resolution (`classpath:` paths) while adding the classic hooks.
- Prove each added type with a focused test, not only by its presence in the jar.

**Non-Goals:**

- Source-compatibility checking of generic signatures and annotations; binary compatibility plus the existing compile tests is the acceptance bar for this change.
- Comparing the `struts-el`, `struts-faces`, `struts-scripting`, `struts-tiles2`, or `struts-mailreader-dao` artifacts.
- Providing the commons-chain surface, including `ActionServlet.initChain()`.
- Adding conformance applications or tag-JSP coverage; that is a separate change.

## Decisions

### 1. japicmp Maven plugin, executed per module on `verify`

Use `com.github.siom79.japicmp:japicmp-maven-plugin` (0.27.0) with the reference artifact as `oldVersion` and the module's built jar as `newVersion`. Bind the `cmp` goal to `verify` in three modules:

| Bridge module | Reference artifact |
|---|---|
| `spring-struts1-core` | `io.github.weblegacy:struts-core:${weblegacy.version}` |
| `spring-struts1-core` (second execution, includes `org.apache.struts.extras.*`) | `io.github.weblegacy:struts-extras:${weblegacy.version}` |
| `spring-struts1-taglib` | `io.github.weblegacy:struts-taglib:${weblegacy.version}` |
| `spring-struts1-tiles` | `io.github.weblegacy:struts-tiles:${weblegacy.version}` |

Set `onlyBinaryIncompatible=true`, `breakBuildOnBinaryIncompatibleModifications=true`, `breakBuildOnSourceIncompatibleModifications=false`, and `ignoreMissingClasses=true`; leave `breakBuildOnModifications` off, because the bridge intentionally adds Spring types and overloads. Compare at `accessModifier=public`: the gate covers the API application code calls, while protected implementation internals (and the classic hooks that focused tests already cover) are not frozen to reference field shapes. Write the HTML and XML reports under `target/japicmp/`, one pair per execution. Define the plugin version and common parameters in the parent `pluginManagement`; each module supplies only its reference artifact.

Alternatives: Revapi (more configuration and a new dependency for no extra signal here); a checked-in signature snapshot (no external artifacts, but it becomes stale and does not prove comparison with the current reference); a CLI script (extra wrapper around the same tool). The Maven plugin keeps the check in the lifecycle and needs no new module.

The reference version is one parent property (`weblegacy.version=1.5.0-RC2`). The exclusions live in one shared file or one parent-level parameter list: `org.apache.struts.chain.*`, `org.apache.struts.dispatcher.*`, `org.apache.struts.tiles.commands.TilesPreProcessor`, `org.apache.struts.action.ActionServlet#initChain()`, and the two members whose signatures take a commons-chain `ActionContext` (`FormBeanConfig#createActionForm(ActionContext)` and `ActionDispatcher#dispatch(ActionContext)`). Each exclusion carries a comment in the parent POM or the shared configuration.

### 2. Reference `Constants` and case-insensitive action paths

Port `org.apache.struts.Constants` as a plain constants class. In `ModuleConfigImpl`, override `setProperty` so the existing `actionConfigs` map is replaced by a `TreeMap<>(String.CASE_INSENSITIVE_ORDER)` when `struts.url.caseSensitive` is `false`, and by a `LinkedHashMap<>` when it is `true` (or absent). Rebuild the map from its current entries so configurations registered before the property is applied survive. Leave `actionConfigIds` untouched, matching the reference.

Alternative: make `findActionConfig` lowercase both sides. Rejected because it would change configured path values and wildcard matching; replacing the map matches the reference implementation.

### 3. `RequestUtils.applicationClass` and class loading

Add `applicationClass(String, ClassLoader)` with the reference fallback chain: supplied loader, then the thread context loader, then `RequestUtils`' loader. Make the one-argument overload delegate to it, and align `applicationInstance(String)` with the same loader selection. This also fixes a real webapp class-loading difference: `Class.forName(className)` uses the caller's loader, not the web application's.

### 4. ActionServlet hooks without duplicating the parser

Add a retained `configDigester` field and a protected `initConfigDigester()` that lazily builds a Digester through a new `StrutsConfigParser.createDigester(boolean)` factory. `parseModuleConfigFile` pushes the module configuration, parses, and clears the stack; `destroyConfigDigester` drops the retained instance. A subclass override therefore participates in parsing instead of being a no-op.

Add `splitAndResolvePaths(String)` that resolves each comma-separated entry: in Boot mode delegate to `EnvironmentServletConfig.resolveResource` (preserving `classpath:` support), otherwise resolve against the servlet context and then the thread context class loader. `initModuleConfig` loops over the returned URLs.

`initChain()` remains absent. It exists in the reference only to configure commons-chain, which the project intentionally does not implement; the japicmp exclusion documents that decision. Alternatives: a no-op `initChain` (misleading and still binary-compatible only by accident) or pulling in commons-chain (out of scope).

### 5. Extras actions live in core

Port `DownloadAction`, `LocaleAction`, and `SwitchAction` into `spring-struts1-core` under the existing `org.apache.struts.extras.actions` package, extending the existing `BaseAction`. The existing `LocalStrings.properties` already contains the switch messages. A separate `spring-struts1-extras` artifact would mirror the reference coordinates more closely, but it changes the dependency story, the publishing list, and the starter setup for no behavioral gain; the project already hosts the dispatch family in core.

`DownloadAction` keeps the reference public nested types `StreamInfo`, `FileStreamInfo`, and `ResourceStreamInfo`, and the public `copy(InputStream, OutputStream)`. `LocaleAction` uses `PropertyUtils.getSimpleProperty`, as the reference does, and stores the locale under `Globals.LOCALE_KEY`. `SwitchAction` uses `ModuleUtils.selectModule` and throws `ServletException` for missing parameters or an unknown prefix.

### 6. Coverage matrix in the migration guide

Add a package/artifact-level matrix to `docs/MIGRATION.md` (not a new site page, so the documented seven-page site navigation stays intact). Each row names the reference area, the bridge status, and the evidence (test class or japicmp report). Update the README "Completed API surface" table with `Constants`, the extras actions, the `applicationClass` overload, and the servlet hooks, and keep the intentional exclusions explicit.

### 7. Tests

Focused tests in core: case-sensitive versus case-insensitive lookup and parsed `set-property`; loader selection for `applicationClass`; `DownloadAction` streaming with a temp file and a servlet resource; `LocaleAction` locale/forward behavior; `SwitchAction` happy path with a mock servlet context and module configuration; ActionServlet hook participation. Use the existing Spring mock request/response and `TomcatTestServer` patterns.

## Risks / Trade-offs

- [japicmp reports reference internals not meant as API] -> Compare at `accessModifier=public`; protected fields and implementation superclass shapes are not frozen. The classic protected hooks that the compatibility spec promises (`initConfigDigester`, `splitAndResolvePaths`) are covered by focused tests instead.
- [Reference artifact dependencies are missing at analysis time] -> `ignoreMissingClasses=true`; the comparison still reports removed classes and members, which is the gate.
- [Japicmp adds build time and a Central download] -> One pinned version, three modules, four comparisons; the plugin caches in the local Maven repository, and CI already caches `~/.m2`.
- [Digester reuse is stateful] -> Parse one file at a time, push the module configuration, and clear the stack in a `finally`; servlet initialization is single-threaded.
- [Case-insensitive map replacement drops entries] -> Copy the current map into the replacement and test both orderings; do not mutate the map a second time if the property is set twice.
- [Porting reference code can carry style or license drift] -> Port the behavior and public surface, adapt to the repository's style (no license header requirement), and run Checkstyle/SpotBugs on `verify`.

## Migration Plan

1. Add the missing API and tests; run `./mvnw verify`.
2. Add the japicmp plugin configuration with an initially minimal exclusion list; run `./mvnw verify`, fix in-scope findings, and add only documented out-of-scope exclusions.
3. Update the docs matrix, README, and CI upload path.
4. If the gate is temporarily too noisy, it can be disabled with `-Djapicmp.skip=true` for a local run; it stays enabled in the default lifecycle and in CI.

Rollback is dependency-only: remove the plugin executions and the added types; no data or deployment migration is involved.

## Open Questions

None.
