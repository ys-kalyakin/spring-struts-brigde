# Configuration

The starter is configured with Spring properties in the `spring.struts1.*` namespace. The classic `ActionServlet` init-param contract (`config`, `config/<prefix>`, `validating`) is read directly from the Spring `Environment` — the defaults match the classic values, so an application that relied on the defaults needs no properties at all.

## Properties

| Property | Default | Description |
|---|---|---|
| `spring.struts1.enabled` | `true` | Master switch: when `false`, the starter registers nothing. |
| `spring.struts1.config` | `/WEB-INF/struts-config.xml` | Configuration resource(s) of the default module — the classic `config` init-param, a comma-separated list. |
| `spring.struts1.config.<prefix>` | — | Configuration of a module — the classic `config/<prefix>` init-param, e.g. `spring.struts1.config.admin=/WEB-INF/struts-config-admin.xml`. |
| `spring.struts1.validating` | `true` | Validate the configuration XML while parsing (the classic `validating` init-param). |
| `spring.struts1.request-processor` | — | Default request processor class for modules that do not declare their own `processorClass`. |
| `spring.struts1.servlet-name` | `action` | Name of the registered front servlet. |
| `spring.struts1.mapping.url-pattern` | `*.do` | URL patterns the front servlet is mapped to (the classic servlet-mapping), as a list: `*.do`, `/action/*`. Also read by a manual `@Import(StrutsEngineConfiguration.class)`; the first pattern is used. |

## Examples

A config on the classpath — equally available to the executable run and a WAR deployment:

```properties
spring.struts1.config=classpath:struts-config.xml
```

Multiple resources for the default module, plus a module configuration:

```properties
spring.struts1.config=/WEB-INF/struts-config.xml,/WEB-INF/struts-config-legacy.xml
spring.struts1.config.admin=/WEB-INF/struts-config-admin.xml
```

Extended front-servlet mapping:

```properties
spring.struts1.mapping.url-pattern=*.do,/action/*
```

Module configs cannot be bound next to the scalar `config` key as a typed map, so they are read from the `Environment` by property name — the classic `config/<prefix>` contract, one property per module prefix.

## Spring MVC interceptors and filters

Interceptors registered for Spring MVC — through `WebMvcConfigurer.addInterceptors` or as `MappedInterceptor` beans — also run for requests routed to Struts actions. Include and exclude path patterns are honored: an interceptor registered for `/api/**` does not run for `/welcome.do`. Interceptors set directly on the `StrutsHandlerMapping` bean run before the MVC interceptors. An interceptor that must not see action traffic should exclude the Struts URL pattern.

The starter registers a `RequestContextFilter` named `springRequestContext` mapped to `/*`, so request-scoped Spring facilities are available to JSPs that are rendered directly. This filter is additive: it does not replace or disable filters registered by the application.

The `ActionServlet` bean is a facade for the classic configuration contract, not a request-handling servlet. The starter maps the `DispatcherServlet` to `spring.struts1.mapping.url-pattern`; `StrutsHandlerMapping` selects the action inside that servlet. No separate `.do` servlet registration is created.

## Custom request processors

A module can replace the built-in request lifecycle by naming a class that
extends `org.apache.struts.spring.RequestProcessor` in its controller
configuration:

```xml
<controller processorClass="com.example.AuditRequestProcessor"/>
```

The engine creates one Spring-managed instance per module, so dependencies
can be injected; it initializes the instance before the first request and
destroys it at shutdown. The instance serves all requests of its module
concurrently, so hook implementations must be stateless or thread-safe. The
classic default and `TilesRequestProcessor` values, as well as an absent
attribute, keep the built-in lifecycle; a class that cannot be loaded or does
not extend the engine's base type fails startup.

A custom processor receives `ServletContext` through `ServletContextAware`
during Spring bean creation (in a web context) and again through `init(...)`
before the first request. Do not use it in the constructor; `@PostConstruct`
is the earliest supported point in a web context.

When `spring.struts1.request-processor` is set, it becomes the default
`processorClass` for every module that leaves the value at the classic default
or empty. A module that declares a custom class (including
`TilesRequestProcessor`) keeps its own value.

The base class exposes the classic lifecycle hooks, in pipeline order:
`processPreprocess`, `processCachedMessages`, `processMultipart`,
`processContent`, `processNoCache`, `processLocale`, `processRoles`,
`processActionForm`, `processPopulate`, `processValidate`, `processForward`,
`processInclude`, `processActionCreate`, `processActionPerform`,
`processForwardConfig`, `processException`. The role, cached-message,
forward/include and action-creation hooks are new in this engine and let a
classic processor subclass keep its authorization, message-cleanup and
instance-creation logic. The full order and porting steps are described in
the [migration guide](MIGRATION.md#custom-request-processors).
