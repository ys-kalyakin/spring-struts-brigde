# Migrating a Struts 1 application to spring-struts1

A guide for an existing Struts 1 application (the compatibility reference is
[weblegacy/struts1](https://github.com/weblegacy/struts1) 1.5.x, the
`jakarta.*` line). The result of the migration: the application runs on
Spring Boot 4.0.x / Spring Framework 7 / embedded Tomcat 11, while
`struts-config.xml`, the JSPs, the tag libraries and the message-resources
remain unchanged.

A complete live example of the migration is
[spring-struts1-apps/demo](https://github.com/ys-kalyakin/spring-struts-brigde/tree/main/spring-struts1-apps/demo);
the section [Checking against the demo](#checking-against-the-demo) shows
that the demo is reproduced strictly by the steps of this guide.

## Step 1. Swap the dependency

Remove the Struts 1 artifacts (weblegacy: `struts1-core`, `struts1-taglib`,
`struts1-tiles` and companions) and add the `io.github.ys-kalyakin.springstruts` artifacts:

| Artifact | What it replaces | When required |
|---|---|---|
| `spring-struts1-core` | `struts1-core` — the engine and the configuration model | always (comes transitively with the starter) |
| `spring-struts1-taglib` | `struts1-taglib` — the bean/html/logic/nested tag libraries + commons-validator | needed if the application renders JSPs with Struts tags |
| `spring-struts1-tiles` | `struts1-tiles` — Tiles definitions and controllers | needed if the application uses Tiles |
| `spring-struts1-starter` | manual engine setup (ContextLoaderListener, web.xml) | always |

The `org.apache.struts.*` packages and the public API are preserved — the
application code compiles unchanged. The commons dependencies (digester,
beanutils, validator, fileupload2) come transitively.

The minimal set for an application with JSPs:

```xml
<dependency>
  <groupId>io.github.ys-kalyakin.springstruts</groupId>
  <artifactId>spring-struts1-starter</artifactId>
</dependency>
<dependency>
  <groupId>io.github.ys-kalyakin.springstruts</groupId>
  <artifactId>spring-struts1-taglib</artifactId>
</dependency>
```

## Step 2. The Spring Boot application class

Add a single class — it is the `java -jar` entry point and the bootstrap in
a standalone container:

```java
@SpringBootApplication
public class MyApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }
}
```

`web.xml` shrinks: the `ActionServlet` declaration (or the classic
`servlet-class`), the `servlet-mapping` and all `init-param`s are removed —
the starter configures the engine. Usually only `display-name` and
`welcome-file-list` remain.

**Mandatory**: remove `metadata-complete="true"` from the `<web-app>` root,
if present — this attribute forbids the container from scanning
`ServletContainerInitializer`s, through which Boot deploys the context, and
the application simply does not start.

## Step 3. Configuration properties

The classic init-param contract is read from Spring properties
(`spring.struts1.*`); the defaults match the classic ones, so an empty
`application.properties` is valid:

| Property | Default | Classic counterpart |
|---|---|---|
| `spring.struts1.config` | `/WEB-INF/struts-config.xml` | init-param `config` (comma-separated list) |
| `spring.struts1.config.<prefix>` | — | init-param `config/<prefix>` (modules) |
| `spring.struts1.validating` | `true` | init-param `validating` |
| `spring.struts1.request-processor` | — | default request processor for modules without an explicit `processorClass` |
| `spring.struts1.mapping.url-pattern` | `*.do` | `servlet-mapping` (list: `*.do`, `/action/*`) |
| `spring.struts1.multipart.mode` | `classic` | — (`classic` keeps the engine parser; `spring` uses a Spring resolver) |
| `spring.struts1.servlet-name` | `action` | `<servlet-name>` |
| `spring.struts1.enabled` | `true` | — (disables the starter entirely) |

A `classpath:` path is supported:
`spring.struts1.config=classpath:struts-config.xml` places the config in
`src/main/resources` — this way it is equally available to the executable
run and the WAR deployment (that is how the demo does it). Module configs
are set with properties suffixed by the module prefix, for example
`spring.struts1.config.admin=/WEB-INF/struts-config-admin.xml`.

The mapping property is also read by a manual
`@Import(StrutsEngineConfiguration.class)`, so the starter and a classic
manual import route with the same pattern; the first pattern in the list is
used. The starter binds the property with Spring Boot's `Binder`, so relaxed
names (`urlPattern`) and YAML-list forms work; it registers the servlet for
every configured pattern plus `/`, and the handler mapping accepts all of
them. The first pattern is used for generated Struts URLs.

`spring.struts1.request-processor` sets a default request processor for
modules that leave `processorClass` at the classic default or empty. A module
that declares its own class keeps it.

## Step 4. Annotations on actions and forms (optional)

The annotations are optional: types declared in `struts-config.xml` are
auto-registered as Spring beans (actions as singletons, forms as prototypes),
so constructor and field injection work without them. The annotations make
the intent explicit and let component scanning register the classes. Direct
instantiation remains only for a classic `web.xml` deployment without a
Spring root context.

```java
@StrutsAction  // org.apache.struts.action.StrutsAction — singleton bean
public class SubscribeAction extends Action {

    private final SubscribeService subscribeService;

    public SubscribeAction(SubscribeService subscribeService) { // @Autowired constructor
        this.subscribeService = subscribeService;
    }
    // execute(...) — the classic contract
}

@StrutsForm  // org.apache.struts.action.StrutsForm — prototype bean
public class SubscribeForm extends ActionForm {
    // set/get pairs for populate, validate(...) — the classic contract
}
```

Semantics: `@StrutsAction` — one instance per application (reused between
requests, like the classic singleton action); `@StrutsForm` — a new instance
per request (form state is not shared). `struts-config.xml` remains the
source of mappings, forms, forwards and message-resources — the annotations
make the classes Spring beans, they do not replace the configuration.

## Action instance scope

`<action singleton="true">` (the default) reuses one action instance per
module. `<action singleton="false">` creates a fresh action instance for
every request; the instance is still created through Spring, so constructor
and field injection and bean post-processors apply. The mapping's flag wins
over an explicitly registered singleton bean: if the same action class is
also a Spring singleton, the non-singleton mapping deliberately receives a
fresh instance instead of that bean. Keep the action stateless either way;
classic actions were shared between requests.

## Common adjustments

- **JSP compilation.** For executable mode add `tomcat-embed-jasper`
  (compile) and `spring-boot-starter-tomcat` (provided — the Boot repackage
  puts it into `WEB-INF/lib-provided`). In a WAR deployment on standalone
  Tomcat, JSP works out of the box.
- **JSPs inside a jar are not supported.** The container compiles JSPs only
  from the webapp directory/WAR: JSP pages must remain in
  `src/main/webapp` (or in the WAR), not in jar libraries.
- **Static resources and Spring MVC.** The front `DispatcherServlet` is
  mapped to the Struts patterns plus `/`, so Spring MVC controllers,
  Actuator, classpath static resources and webapp-root resources stay
  reachable. The JSP servlet keeps `*.jsp`. No separate default-servlet
  registration is created in the embedded runtime.
- **404 errors.** With the root mapping, unclassified paths flow through
  Boot's normal error handling instead of a dedicated `/error` servlet
  mapping.
- **Multipart/upload.** The classic mode (default) keeps the engine parser
  and `<controller>` limits. Set `spring.struts1.multipart.mode=spring` to
  use a Spring `MultipartResolver` for both `MultipartFile` controllers and
  classic `FormFile` actions; the resolver's limits then apply to both.
- **RequestContextFilter.** The starter registers it as a Boot filter — the
  request context is available to direct JSP requests too, not only to
  forwards.
- **Do not declare `tomcat-embed-*` manually** in compile/test/optional
  scopes: Maven's "nearest" dependency marker shades the transitive one, and
  Tomcat may drop out of the assembled WAR. Let Tomcat come from
  `spring-boot-starter-tomcat`.

## Message sources and locale

`MessageResourcesMessageSource` now obeys the Spring contract: missing codes
throw `NoSuchMessageException` unless a default is supplied. Boot's
application `messageSource` stays primary and the Struts bundle is appended to
its parent chain (an existing parent is preserved), so `spring:message`
resolves both `messages.properties` keys and Struts keys; named bundles are
available under their keys when free. The classic `???locale.key???` text
remains in the Struts tags.

The request processor sets `LocaleContextHolder` to the Struts session or
request locale, so `spring:message` follows a language change made through
Struts. The servlet restores the previous context after the request.

## Form beans must not be singletons

If a form class declared in `struts-config.xml` is registered by the
application as a plain Spring bean (a `@Component`/`@Bean` without a scope,
which defaults to singleton), **startup fails** with an error naming the form
type, the bean, and the fix.

Why: a singleton form instance is shared by every session and every user —
two requests would read and write the same fields concurrently. The form
lifecycle assumes fresh state per request (or per session when the mapping
declares `scope="session"`), so a singleton form was never a valid
configuration; the engine now refuses it at startup instead of silently
serving shared mutable state.

How to migrate: scope the form bean as
`@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)` (a new instance per
request), or `@RequestScope`/`@SessionScope` when you want Spring to manage
the lifetime. The auto-registered beans and `@StrutsForm` classes are
prototype already — the failure can only be caused by an explicit user
definition.

## Cancel handling

The cancel parameter (`org.apache.struts.action.CANCEL` or the
`html:cancel` variant) skips form validation only when the mapping declares
`cancellable="true"`. A cancel request on a mapping without that attribute
raises `org.apache.struts.action.InvalidCancelException`; the action does
not run unless a declared `<exception>` handler for that exception handles
it. Ordinary requests validate normally. This is the safe opt-in rule
described in the [security notes](security.md#cancel-handling), not the
historical unconditional validation bypass.

## Selective populate and reset

The `<action>` attributes `populate` and `reset` control whether the form is
populated from the request and reset before population. Both default to
`all`, which keeps the classic behavior. The value is a comma-separated list
of event names:

| Event | Applies when |
|---|---|
| `all` | always |
| `none` | never |
| `request` | an ordinary client request (not forwarded or included) |
| `forward` | the request reached the action through a forward |
| `include` | the request reached the action through an include |
| `chain` | the request was forwarded from another action |
| `cancel` | the cancel parameter is present |

For example, `<action path="/Save" populate="request" reset="request">`
resets and populates only on a direct submit, not when another action
forwards to `/Save`. The selectors apply to both request- and session-scoped
forms; the session form mutex window is unchanged.

## Classic web.xml deployment

Besides the Boot starter, an existing `web.xml` can declare the classic
servlet directly:

```xml
<servlet>
  <servlet-name>action</servlet-name>
  <servlet-class>org.apache.struts.action.ActionServlet</servlet-class>
  <init-param>
    <param-name>config</param-name>
    <param-value>/WEB-INF/struts-config.xml</param-value>
  </init-param>
  <load-on-startup>1</load-on-startup>
</servlet>
<servlet-mapping>
  <servlet-name>action</servlet-name>
  <url-pattern>*.do</url-pattern>
</servlet-mapping>
```

The servlet processes `doGet`/`doPost` through the same populate, validate,
execute and forward lifecycle as Boot mode. Modules use the classic
`config/<prefix>` init-params; requests such as `/admin/report.do` select the
`/admin` module and its `/report` mapping. Every servlet mapping returned by
the container registration is tried; the first one is used for classic URL
construction (`*.do` is the fallback).

Classic mode uses direct instantiation by default. If the web application
registers a Spring root context (for example through
`ContextLoaderListener`), the servlet discovers it and resolves actions,
forms and processors through Spring instead — the idiomatic way to get
dependency injection in classic deployments. `ActionServlet.getRequestProcessor(moduleConfig)`
returns the processor serving a module.

### Classic RequestProcessor compatibility

`org.apache.struts.action.RequestProcessor` is available as a subclass of the
engine processor. Existing subclasses compile and the shared hooks
`processRoles`, `processCachedMessages` and `processActionCreate` run at the
corresponding pipeline stages. The classic `processForward`/`processInclude`
hooks use the opposite return convention (`true` means "continue"), so they
are not bridged; override the engine hooks or use `processForwardConfig`
instead. The migration guide's [custom processor](#custom-request-processors)
section describes the engine hooks.

### Tiles compatibility

`org.apache.struts.tiles.TilesRequestProcessor` and
`RedeployableActionServlet` are available for existing imports and
`processorClass` values. The engine resolves Tiles definitions through a
`TilesDefinitionForwardResolver` registered as a normal Spring bean
definition. If the application declares its own `DefinitionForwardResolver`,
that resolver wins and the plugin does not add a second one. `TilesPreProcessor`
is not provided because it depends on commons-chain.

## Compatibility coverage matrix

The build compares the bridge's public API with the published weblegacy/struts1
`1.5.0-RC2` artifacts during `./mvnw verify` (japicmp). Each row names the
reference area, its status, and the evidence that proves it. Reports are
written under `target/japicmp/` in the corresponding module.

| Reference area | Bridge status | Evidence |
|---|---|---|
| `struts-core`: `org.apache.struts.action`, `config`, `util`, `validator`, `upload`, `spring` compatibility types | Ported; public API gate passes | `spring-struts1-core/target/japicmp/core-api-compat.{diff,xml,html}`; unit tests in `spring-struts1-core/src/test/java` |
| `struts-core`: `org.apache.struts.Constants` and `struts.url.caseSensitive` | Ported | `ModuleConfigTest` (default, `true`, `false`, parsed `set-property`) |
| `struts-core`: `RequestUtils.applicationClass(String, ClassLoader)` | Ported with the reference loader fallback | `RequestUtilsApplicationClassTest` |
| `struts-core`: classic `ActionServlet` hooks `initConfigDigester`, `splitAndResolvePaths` | Ported; protected hooks are covered by focused tests | `ActionServletHooksTest` |
| `struts-extras`: `org.apache.struts.extras.actions` (`DownloadAction`, `LocaleAction`, `SwitchAction` and the existing dispatch family) | Ported into `spring-struts1-core`; public API gate passes | `spring-struts1-core/target/japicmp/extras-api-compat.{diff,xml,html}`; `DownloadActionTest`, `LocaleActionTest`, `SwitchActionTest` |
| `struts-taglib`: bean/html/logic/nested tag libraries | Ported; public API gate passes | `spring-struts1-taglib/target/japicmp/taglib-api-compat.{diff,xml,html}`; taglib tests and the ported JSP applications |
| `struts-tiles`: Tiles 1.x definitions, controllers and tag library | Ported; public API gate passes | `spring-struts1-tiles/target/japicmp/tiles-api-compat.{diff,xml,html}`; Tiles tests and the examples application |
| Reference applications: `blank`, `cookbook`, `examples`, `mailreader`, `mailreader-dao` | Ported as integration tests | `spring-struts1-apps/*` test suites |
| `struts-el`, `struts-faces`, `struts-scripting`, `struts-tiles2` | Out of scope | not compared or published |
| `org.apache.struts.chain.*`, `org.apache.struts.dispatcher.*`, `ActionServlet#initChain()`, `TilesPreProcessor` | Out of scope by design | japicmp exclusions in the parent POM with rationales; a non-default `dispatcher` remains a startup error |

`ActionServlet#initChain()` is intentionally absent: it exists in the
reference only to configure commons-chain, which this project does not
implement. The corresponding japicmp exclusion is declared in the parent POM
next to the other documented exclusions.


The engine implements the classic `<controller>` configuration partially.
To keep a migration honest, startup validates every module's `<controller>`
against what the engine implements: a configuration that relies on an
unimplemented setting fails the startup with an actionable error instead of
silently skipping the configured logic.

| `<controller>` setting | Treatment | Why |
|---|---|---|
| `catalog` / `command` other than the classic defaults (`struts` / `servlet-standard`) | **startup error** | commons-chain configuration has no meaning on the engine |
| `bufferSize` other than the classic default (`4096`) | **warning**, the application starts | a tuning knob with no implemented effect; uploads use the container's multipart settings |

`TilesRequestProcessor` is accepted because the engine implements
tiles-forward behavior natively. Every other controller setting — the
multipart limits, `locale`, `contentType`, `nocache`, the forward/page
patterns — is honored.

Action mappings have the same fail-fast policy for settings the engine
cannot honor:

| `<action>` setting | Treatment | Why |
|---|---|---|
| `catalog` / `command` other than the classic defaults (`struts` / `servlet-standard`) | **startup error** | commons-chain configuration has no meaning on the engine |
| `dispatcher` | **startup error** | the public dispatcher API is not implemented yet; remove the attribute to use the built-in dispatch behavior |

The error names the property, the value, the action path and the module, so
the offending mapping is immediately identifiable. The lifecycle attributes
`singleton`, `populate` and `reset` are implemented (see the sections above).

## Custom request processors

`processorClass` is supported per module. A class extending
`org.apache.struts.spring.RequestProcessor` replaces the built-in request
lifecycle for that module; the classic default
(`org.apache.struts.action.RequestProcessor`),
`org.apache.struts.tiles.TilesRequestProcessor`, an empty value or an absent
attribute keep the built-in lifecycle. A class that cannot be loaded or does
not extend the engine's base type fails startup with an error naming the
property, the value, the module prefix and the required superclass.

```xml
<controller processorClass="com.example.AuditRequestProcessor"/>
```

The processor is created through Spring once per module, so dependencies can
be injected:

```java
package com.example;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.spring.RequestProcessor;
import org.springframework.beans.factory.annotation.Autowired;

public class AuditRequestProcessor extends RequestProcessor {

    @Autowired
    private AuditService auditService;

    @Override
    protected boolean processPreprocess(HttpServletRequest request,
        HttpServletResponse response) {
        auditService.record(request);
        return true; // false only when this hook completed the response
    }
}
```

The processor receives `ServletContext` through `ServletContextAware` during
bean creation (in a web context) and again through `init(...)` before the first
request. Do not use it in the constructor; `@PostConstruct` is the earliest
supported point in a web context. The starter's
`spring.struts1.request-processor` property supplies the default class for
modules that do not declare one.

The engine exposes these hooks, in pipeline order:

- `processPreprocess` — before every other stage; return `false` when the
  response is complete and the rest of the pipeline must be skipped.
- `processCachedMessages` — removes session messages a previous page has
  already accessed.
- `processMultipart`, `processContent`, `processNoCache`, `processLocale` —
  request preparation.
- `processRoles` — checks the mapping's `roles`; return `false` after
  sending 403 to stop the pipeline.
- `processActionForm`, `processPopulate`, `processValidate` — form lifecycle;
  `processValidate` returning `true` stops the pipeline.
- `processForward`, `processInclude` — mapping-level forward/include; return
  `true` when the mapping declared one and it was processed.
- `processActionCreate` — creates the action instance; the default resolves
  it through Spring and attaches the compatibility servlet.
- `processActionPerform` — invokes the action and returns its forward.
- `processForwardConfig` — forward or redirect, including Tiles definitions
  resolved through `DefinitionForwardResolver` beans.
- `processException` — declarative exception handling.

`init(ActionServlet, ModuleConfig, ServletContext,
StrutsInstanceResolver)` is called once before the first request; subclasses
overriding it must call `super.init`. `destroy()` is called at application
shutdown. One instance serves all requests of its module, and the hooks run
concurrently: implementations must be stateless or thread-safe.

Porting a classic processor is a source change, not just a dependency swap:
change the superclass to `org.apache.struts.spring.RequestProcessor`, adjust
the hook signatures to the engine's parameters, and keep `processorClass`
pointing at the ported class. The classic-only API (`processPath`,
module-relative forward helpers and commons-chain integration) is not part
of the engine; keep that logic in a servlet filter, a Spring MVC
interceptor, or an overridden hook. Spring MVC interceptors
registered through `WebMvcConfigurer.addInterceptors` (and
`MappedInterceptor` beans) run for action requests too, and their path
patterns are honored; an interceptor that must not see action traffic should
exclude the Struts servlet mapping. The engine's base class is not
source-compatible with classic
`org.apache.struts.action.RequestProcessor` subclasses.

## Checking against the demo

The demo
[spring-struts1-apps/demo](https://github.com/ys-kalyakin/spring-struts-brigde/tree/main/spring-struts1-apps/demo)
is a classic Struts application (a subscription form with validation and
forwards), migrated strictly by the steps above. The migration delta is
four files:

1. `pom.xml` — dependencies: starter + taglib + jasper (+ provided
   starter-tomcat and servlet-api), the Boot repackage plugin (step 1, the
   jasper adjustment);
2. `src/main/java/demo/DemoApplication.java` — the application class
   (step 2);
3. `@StrutsAction` on `SubscribeAction` (with an injected `SubscribeService`)
   and `@StrutsForm` on `SubscribeForm` (step 4);
4. `src/main/resources/application.properties` —
   `spring.struts1.config=classpath:struts-config.xml` (step 3).

Everything else — `struts-config.xml`, the JSPs, the message-resources
(`demo.Messages`) — are classic artifacts left unchanged.

To verify the build and both modes:

```bash
./mvnw -pl spring-struts1-apps/demo verify          # integration tests of the WAR on Tomcat + a Boot run
./mvnw -pl spring-struts1-apps/demo package
java -jar spring-struts1-apps/demo/target/demo.war  # http://localhost:8080/subscribe.do
```

The version compatibility matrix is in the
[README](https://github.com/ys-kalyakin/spring-struts-brigde#compatibility).
