# Tasks

## 1. Reference constants and case-sensitive URL behavior

- [x] 1.1 Add `org.apache.struts.Constants` with `STRUTS_URL_CASESENSITIVE` and verify the class compiles and the constant value matches the reference.
- [x] 1.2 Implement `ModuleConfigImpl.setProperty` map replacement for `struts.url.caseSensitive` and verify default, `true`, and `false` lookups in `ModuleConfigTest`.
- [x] 1.3 Add a parsing test with a `<set-property key="struts.url.caseSensitive" value="false"/>` configuration and verify the parsed module resolves action paths case-insensitively.

## 2. Application class loading

- [x] 2.1 Add `RequestUtils.applicationClass(String, ClassLoader)` with the reference fallback chain, delegate the existing overload to it, and align `applicationInstance(String)`; verify with a recording class loader in `RequestUtilsApplicationClassTest`.

## 3. Classic servlet hooks

- [x] 3.1 Extract `StrutsConfigParser.createDigester(boolean)` and add `ActionServlet.initConfigDigester()`, retained digester state, parse-through-hook, and `destroyConfigDigester` cleanup; verify a subclass override participates in parsing in `ActionServletHooksTest`.
- [x] 3.2 Add `ActionServlet.splitAndResolvePaths(String)` and route `initModuleConfig` through it, preserving Boot `classpath:` resolution and classic servlet-context resolution; verify a comma-separated list and a missing resource in `ActionServletHooksTest`.
- [x] 3.3 Document that `initChain()` remains absent because commons-chain is out of scope, and verify the statement matches the japicmp exclusion list.

## 4. Extras actions

- [x] 4.1 Port `DownloadAction` with `StreamInfo`, `FileStreamInfo`, `ResourceStreamInfo`, `copy`, and buffer-size behavior; verify file bytes, content type, null forward, and copied count in `DownloadActionTest`.
- [x] 4.2 Port `LocaleAction` and verify language/country locale selection and the page-versus-success forward in `LocaleActionTest`.
- [x] 4.3 Port `SwitchAction` and verify module selection, forward, missing-parameter failure, and unknown-prefix failure in `SwitchActionTest`.
- [x] 4.4 Confirm the existing `LocalStrings.properties` contains the switch and download-related messages and add any missing reference keys; verify `SwitchActionTest` and `LocaleActionTest` resolve their messages without `???`.

## 5. Reference API gate

- [x] 5.1 Add the pinned `weblegacy.version` property and the japicmp plugin management in the parent POM; verify the version is referenced from one place only.
- [x] 5.2 Add japicmp executions for core (against `struts-core`), core extras (against `struts-extras`, included to `org.apache.struts.extras.*`), taglib, and tiles; verify `./mvnw -pl spring-struts1-core -am verify` produces the report files under `target/japicmp/`.
- [x] 5.3 Run the gate and resolve every in-scope finding; add only the documented exclusions (`chain`, `dispatcher`, `TilesPreProcessor`, `ActionServlet#initChain`) with rationales; verify `./mvnw verify` passes with the exclusions.
- [x] 5.4 Prove the gate fails on a real removal: temporarily remove one public reference member, run `./mvnw -pl spring-struts1-core verify` expecting failure, restore the member, and verify the build passes again.
- [x] 5.5 Add the japicmp report directory to the CI static-analysis upload; verify the workflow YAML lists the new path.

## 6. Documentation and coverage matrix

- [x] 6.1 Add the package/artifact coverage matrix with status and evidence to `docs/MIGRATION.md`, including the intentional exclusions; verify `mkdocs build --strict` succeeds (install `requirements-docs.txt` if needed).
- [x] 6.2 Update the README "Completed API surface" table with `Constants`, the extras actions, `applicationClass`, and the servlet hooks, and keep the out-of-scope list aligned with the exclusions; verify every claimed type exists in the built jars.
- [x] 6.3 Document the japicmp gate and its local skip switch in the build/quality section; verify the documented command runs as written.

## 7. Integration verification

- [x] 7.1 Run the full `./mvnw verify` on a clean state and verify all unit, integration, static-analysis, and japicmp checks pass.
- [x] 7.2 Run `openspec validate complete-api-compatibility --strict` and verify the change validates with no errors.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result and the main specs updated by the deltas.
