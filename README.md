# spring-struts-bridge

[![CI](https://github.com/ys-kalyakin/spring-struts-brigde/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ys-kalyakin/spring-struts-brigde/actions/workflows/ci.yml)
[Documentation](https://ys-kalyakin.github.io/spring-struts-brigde/)

A recreation of the **Struts 1** framework on top of modern Spring. An existing Struts 1 application migrates to a current stack by swapping the dependency, adding the Spring Boot starter, and making minimal code changes — annotations on forms and actions so they become Spring beans. The compatibility reference is [weblegacy/struts1](https://github.com/weblegacy/struts1) (the 1.5.x line, `jakarta.*`): its API, TLDs, and test applications serve as the yardstick for this implementation.

## Key principles

- the `org.apache.struts.*` packages and the public Struts 1 API are preserved — replacing the artifact keeps your code compiling;
- `struts-config.xml` remains the source of configuration; actions and forms become Spring beans;
- the Struts tag libraries (bean, html, logic, nested, tiles) work with the same URIs and TLDs on the Spring engine.

## Compatibility

| Component | Version |
|---|---|
| Java | 17+ |
| Spring Boot | 4.0.x (build and tests verified on 4.0.9) |
| Spring Framework | 7.0.x — aligned with Boot via the imported `spring-boot-dependencies` BOM |
| Container | embedded Tomcat 11 (standalone Tomcat 11 for WAR deployment), `jakarta.servlet` 6.1 |
| API compatibility | weblegacy/struts1 1.5.x (`jakarta.*`) |

### Completed API surface

| Area | Included |
|---|---|
| `Action` | `addErrors`, `addMessages`, `generateToken`, `getErrors`, `getMessages`, `setLocale`, `LOGIN`, `saveMessages(HttpSession, ...)`, `execute(ServletRequest, ServletResponse)` |
| Messages | `ActionMessages`/`ActionErrors` copy constructors, ordered properties, protected `ActionMessageItem` |
| `RequestUtils` | `absoluteURL`, `actionURL`, `printableURL`, `serverURL`, request-state helpers, `applicationClass(String, ClassLoader)` with the reference loader fallback |
| Configuration | action/forward chain properties, form dynamic/restricted accessors, `ModuleConfig.setPrefix`/removal hooks, message-resource mode/loading hooks, missing `Globals` constants, `struts.url.caseSensitive` |
| Public classes | `ImageButtonBean`, `Constants`, `ConfigHelper`, `ConfigHelperInterface`, `ModuleConfigPostProcessor`, `ServletContextWriter`, `ForwardingActionForward`, `RedirectingActionForward`, `RequestActionMapping`, `SessionActionMapping` |
| Extras actions | `DownloadAction` (with `StreamInfo`, `FileStreamInfo`, `ResourceStreamInfo`), `LocaleAction`, `SwitchAction` |
| Classic deployment | `ActionServlet` request API and web.xml mode, optional Spring DI through the root context, `initConfigDigester`, `splitAndResolvePaths`, the `org.apache.struts.action.RequestProcessor` compatibility type, `TilesRequestProcessor`, `RedeployableActionServlet` |

Intentionally out of scope: commons-chain (`org.apache.struts.chain.*`), `ActionServlet#initChain()`, the dispatcher API, `strutsel`, scripting, JSF/Faces, Tiles 2, and `TilesPreProcessor` (it depends on commons-chain). A non-default `dispatcher` remains a startup error.

## Modules

Group `io.github.ys-kalyakin.springstruts`:

| Artifact | Purpose |
|---|---|
| `spring-struts1-core` | the engine: configuration model (commons-digester), request lifecycle (`StrutsHandlerMapping`/`StrutsHandlerAdapter`), the `ActionServlet` facade, `MessageResources` on top of Spring `MessageSource`, the `@StrutsAction`/`@StrutsForm` annotations |
| `spring-struts1-taglib` | the struts-bean/html/logic/nested tag libraries with the classic URIs and TLDs, plus commons-validator (`ValidatorPlugIn`) |
| `spring-struts1-tiles` | Tiles definitions, controllers, and `TilesAction` (the 1.x-compatible stack) |
| `spring-struts1-starter` | Spring Boot auto-configuration of the engine: `spring.struts1.*` properties, front-servlet registration for the classic mappings plus the root mapping, `RequestContextFilter`, and coexistence with Spring MVC, Actuator and static resources |

The ported weblegacy test applications (`spring-struts1-apps/` — `blank`, `examples`, `cookbook`, `mailreader`) run as the integration-test suite against the assembled starter; [`spring-struts1-apps/demo`](spring-struts1-apps/demo/) is a minimal migration example. The internal [`spring-struts1-test-support`](spring-struts1-test-support/) module holds the embedded-Tomcat test server shared by all integration tests — it is consumed with test scope and never published.

## Getting started

Add the starter (it brings the whole engine) and the tag libraries your JSPs use:

```xml
<dependency>
  <groupId>io.github.ys-kalyakin.springstruts</groupId>
  <artifactId>spring-struts1-starter</artifactId>
  <version>0.1.3</version>
</dependency>
<dependency>
  <groupId>io.github.ys-kalyakin.springstruts</groupId>
  <artifactId>spring-struts1-taglib</artifactId>
  <version>0.1.3</version>
</dependency>
<!-- Only if you use Tiles: -->
<dependency>
  <groupId>io.github.ys-kalyakin.springstruts</groupId>
  <artifactId>spring-struts1-tiles</artifactId>
  <version>0.1.3</version>
</dependency>
```

Point the starter at your `struts-config.xml`:

```properties
spring.struts1.config=classpath:struts-config.xml
```

Optionally, annotate your actions and forms with `@StrutsAction` / `@StrutsForm` to turn them into Spring beans.

Then follow the step-by-step [migration guide](docs/MIGRATION.md), or look at [spring-struts1-apps/demo](spring-struts1-apps/demo/) — a working migrated application.

## Code quality checks

The build enforces code style (Checkstyle) and bug patterns (SpotBugs) on every module during `./mvnw verify`; any violation or finding fails the build. The same lifecycle compares the public API of the core, taglib and tiles artifacts with the pinned weblegacy/struts1 `1.5.0-RC2` reference (japicmp); a binary incompatibility fails the build. Reports are written under `target/japicmp/` and uploaded with the static-analysis reports in CI. The ruleset lives in [config/checkstyle.xml](config/checkstyle.xml) (with documented exclusions in [config/checkstyle-suppressions.xml](config/checkstyle-suppressions.xml)), the SpotBugs exclusion policy in [config/spotbugs-exclude.xml](config/spotbugs-exclude.xml) — every exclusion carries a written rationale and is scoped as tightly as possible.

To run the checks alone:

```bash
./mvnw checkstyle:check spotbugs:check
```

To skip the reference API comparison for a local iteration (it stays enabled in the default lifecycle and in CI):

```bash
./mvnw -Djapicmp.skip=true verify
```

Generated code (the ANTLR validwhen parser, JMH-generated benchmark classes) is not analyzed.

## Publishing

Library artifacts are published to [Maven Central](https://central.sonatype.com/) under the group `io.github.ys-kalyakin.springstruts`:

| Artifact | Kind |
|---|---|
| `spring-struts1-parent` | pom (parent) |
| `spring-struts1-core` | jar |
| `spring-struts1-taglib` | jar |
| `spring-struts1-tiles` | jar |
| `spring-struts1-starter` | jar |

Each jar is published with `sources` and `javadoc` classifiers and signed with the maintainer's GPG key. The demo applications and the benchmarks module are not published.

### Consuming

Release artifacts resolve from Maven Central with no extra repository configuration. Development (`-SNAPSHOT`) builds resolve from the Central Portal snapshot repository — add this repository while on a snapshot version and drop it once you use a release:

```xml
<repository>
  <id>central-portal-snapshots</id>
  <url>https://central.sonatype.com/repository/maven-snapshots/</url>
  <releases><enabled>false</enabled></releases>
  <snapshots><enabled>true</enabled></snapshots>
</repository>
```

### Snapshot policy

Every successful build of `main` (the CI `publish-snapshots` job) refreshes the `-SNAPSHOT` artifacts in the portal snapshot repository. A failing build never updates snapshots, and release versions are never published to the snapshot repository.

### Release runbook

Prerequisites (one-time):

- the repository secrets `CENTRAL_USERNAME` and `CENTRAL_TOKEN` (a Central Portal user token from your [central.sonatype.com](https://central.sonatype.com/) account);
- a GPG key pair for signing (the Portal does not offer server-side signing): `gpg --full-generate-key`, then publish the public key — `gpg --keyserver keyserver.ubuntu.com --send-keys <keyid>` — and add the repository secrets `GPG_PRIVATE_KEY` (output of `gpg --armor --export-secret-keys <keyid>`) and `GPG_PASSPHRASE`.

Cutting a release:

1. On a clean, up-to-date `main` run `./mvnw -B release:prepare` — it runs the full verification build, sets the release version, pushes the tag `v<version>` and bumps the working version to the next `-SNAPSHOT`.
2. The pushed tag triggers the `Release` workflow, which runs the full build and publishes to Maven Central; the job completes only after the portal has published the bundle.
3. Verify the artifacts on [central.sonatype.com](https://central.sonatype.com/) — the released version is immutable; any fix ships as a new version.

## Notes

Form population runs on the engine's Spring `ConversionService` with the semantics of the default commons-beanutils registry (Boolean literals, zero values for malformed numbers, JDBC formats for `java.sql` dates; the behavior is pinned by fixture tests) — converters an application registers in the static `ConvertUtils` registry do not affect form filling. commons-beanutils remains a dependency for the public API (the `DynaBean` hierarchy of dynamic forms) and the validator.
