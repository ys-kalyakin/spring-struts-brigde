# spring-boot-starter Specification

## Purpose

Automatic configuration of the Struts 1 engine on Spring Boot: adding the starter dependency replaces manual setup (web.xml with DispatcherServlet, init-params, and importing the engine configurations); the classic init-param contract is carried over into properties.

## Requirements

### Requirement: Automatic engine configuration
Adding the `spring-struts1-starter` dependency to a Spring Boot application SHALL automatically register all beans of the Struts 1 engine — the `ActionServlet` facade, request processing (handler mapping and handler adapter), the instance resolver, and the registrar of types from struts-config — without the application manually importing the engine configurations. Behavior SHALL be equivalent to manually importing `StrutsEngineConfiguration`.

#### Scenario: Boot application without manual configuration
- **WHEN** a Spring Boot application adds `spring-struts1-starter` and sets the struts-config location via starter properties
- **THEN** the engine beans are registered, and a request to an action is handled by the full lifecycle (populate → validation → execute → forward), as with manual configuration

#### Scenario: Classic mode keeps working
- **WHEN** a WAR application configures the engine via web.xml and manual configuration imports without the starter
- **THEN** the engine works as before; the starter is not required by the engine

### Requirement: Front servlet registration and mapping
The starter SHALL register the application's `DispatcherServlet` for the Spring Boot application with a mapping pattern taken from the property `spring.struts1.mapping.url-pattern` (default `*.do`; a list of patterns is supported). The engine's request processing mapping SHALL follow the same property: suffix (`*.do`) and path-mapped (`/action/*`) mappings are consistent between the servlet and the engine.

#### Scenario: Default mapping
- **WHEN** the application does not configure a mapping pattern
- **THEN** requests to `/x.do` are handled by the action with `path="/x"`, and requests to paths outside the mapping do not reach the engine

#### Scenario: Path-mapped mapping via the property
- **WHEN** `spring.struts1.mapping.url-pattern=/action/*` and a request to `/action/x` arrives
- **THEN** the request is handled by the action with `path="/x"`

### Requirement: Classic init-param contract via properties
The starter SHALL pass the classic-contract parameters (`config`, `config/<prefix>`, `validating`) to the `ActionServlet` facade from `spring.struts1.*` properties instead of web.xml init-params. Parameter semantics SHALL match the web.xml init-params.

#### Scenario: Configuration from properties
- **WHEN** the application sets `spring.struts1.config=classpath:struts-config.xml`
- **THEN** the configuration is loaded from the specified resource and `getServlet().getInitParameter("config")` returns the same value

#### Scenario: Module configuration
- **WHEN** the application sets `spring.struts1.config.admin=/WEB-INF/struts-admin.xml`
- **THEN** the module with prefix `/admin` is parsed from the specified file on par with the default module

#### Scenario: Default values
- **WHEN** the application does not set configuration properties
- **THEN** `config` defaults to `/WEB-INF/struts-config.xml`, and XML validation during parsing is enabled

#### Scenario: Missing configuration file
- **WHEN** `spring.struts1.config` points to a non-existent resource
- **THEN** application startup fails with an error naming the file

### Requirement: Conditional tag library services integration
The starter SHALL automatically wire in the tag library services if the `spring-struts1-taglib` module is on the classpath, and SHALL not require any further action from the application for them to work. When the module is absent from the classpath, the starter SHALL work without them.

#### Scenario: Tag library on the classpath
- **WHEN** the application adds `spring-struts1-starter` and `spring-struts1-taglib`
- **THEN** the tag library services are registered and Struts JSP tags work without manually importing their configuration

#### Scenario: Tag library absent
- **WHEN** the classpath has the starter but no `spring-struts1-taglib`
- **THEN** the application starts without the tag library services and without startup errors

### Requirement: Disabling the starter
The starter SHALL support being fully disabled via the property `spring.struts1.enabled=false`: the engine beans and front servlet are not registered, and the Spring Boot application works without starter intervention.

#### Scenario: Disabling via the property
- **WHEN** the application sets `spring.struts1.enabled=false`
- **THEN** the engine beans and the starter's `DispatcherServlet` are not registered, and the MVC application works with its own controllers

### Requirement: ActionServlet facade is not a mapped servlet
The starter SHALL initialize the `ActionServlet` as a facade for the classic configuration contract and SHALL NOT register it as a request-handling servlet. The `DispatcherServlet` SHALL own the configured Struts servlet mapping.

#### Scenario: Facade is initialized without a servlet mapping
- **WHEN** the starter is active
- **THEN** the `ActionServlet` bean is initialized and no servlet registration maps it to the Struts URL pattern or another request path

#### Scenario: Action requests go through the DispatcherServlet
- **WHEN** a request `GET /Welcome.do` matches the configured Struts mapping
- **THEN** the `DispatcherServlet` handles the request and the Struts handler mapping selects the action

### Requirement: Request-context filter is additive
The starter SHALL register a `RequestContextFilter` under the `springRequestContext` name for request-scoped access from JSPs and SHALL NOT replace or disable filters registered by the application.

#### Scenario: Built-in filter is registered
- **WHEN** the starter is active
- **THEN** a `springRequestContext` filter registration with URL pattern `/*` exists

#### Scenario: Application filter coexists
- **WHEN** the application registers its own filter
- **THEN** both the application filter and `springRequestContext` are registered and the application filter chain still runs

### Requirement: Default request processor property
The starter SHALL accept `spring.struts1.request-processor` as the default request processor class for modules that do not declare an explicit custom `processorClass` in their configuration. An explicit module value SHALL take precedence.

#### Scenario: Property applies to an unconfigured module
- **WHEN** the application sets `spring.struts1.request-processor=com.example.AuditProcessor` and a module's configuration leaves `processorClass` at the built-in default
- **THEN** that module uses `com.example.AuditProcessor` as its request processor

#### Scenario: Explicit module value wins
- **WHEN** the property is set and a module declares its own `processorClass` in `struts-config.xml`
- **THEN** the module keeps its declared class

### Requirement: Startup reports the front servlet
The starter SHALL log the registered front servlet name and the Struts URL patterns it serves at INFO during startup.

#### Scenario: Front servlet is reported
- **WHEN** the starter registers the front servlet with `spring.struts1.mapping.url-pattern=*.do`
- **THEN** an INFO record names the servlet and the `*.do` pattern
