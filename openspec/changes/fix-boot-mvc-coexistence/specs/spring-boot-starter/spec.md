# Spec Delta

## ADDED Requirements

### Requirement: Typed starter properties are the single source of truth
The starter SHALL read every `spring.struts1.*` property that affects servlet registration or request routing from the bound configuration, honoring relaxed names and YAML list values. The servlet registration and the engine mapping SHALL use the same resolved values.

#### Scenario: YAML list mapping
- **WHEN** the application declares `spring.struts1.mapping.url-pattern` as a YAML list with `/action/*`
- **THEN** both the servlet registration and the engine mapping use `/action/*`

#### Scenario: Relaxed property name
- **WHEN** the application declares the mapping property in camelCase
- **THEN** the starter resolves it exactly as the kebab-case form

#### Scenario: No divergent defaults
- **WHEN** the mapping property is absent
- **THEN** the servlet registration and the engine mapping both use `*.do`

### Requirement: Spring MVC, Actuator and static resources remain reachable
When the starter is active, requests outside the Struts mapping SHALL be served by the application's Spring MVC controllers, Actuator endpoints, or static resource handling as configured, not forced into a container 404.

#### Scenario: REST controller
- **WHEN** the application exposes `GET /api/ping` and the Struts mapping is `*.do`
- **THEN** the REST controller handles `/api/ping`

#### Scenario: Actuator endpoint
- **WHEN** Actuator is on the classpath and the Struts mapping is `*.do`
- **THEN** `/actuator/health` is served by Actuator

#### Scenario: Classpath static resource
- **WHEN** the application serves `classpath:/static/app.css` and the Struts mapping is `*.do`
- **THEN** `GET /app.css` returns the static resource

### Requirement: Classic webapp resources remain reachable
JSP pages and static resources under the web application root SHALL remain reachable as in a classic Struts application, including when the front servlet uses a root mapping for coexistence.

#### Scenario: JSP page
- **WHEN** a request asks for `/pages/Welcome.jsp` and the file exists in the web application
- **THEN** the JSP is rendered

#### Scenario: Webapp-root static resource
- **WHEN** a request asks for `/css/app.css` and the file exists under the web application root
- **THEN** the static resource is returned

## MODIFIED Requirements

### Requirement: Front servlet registration and mapping
The starter SHALL register the application's `DispatcherServlet` so that every pattern in `spring.struts1.mapping.url-pattern` (default `*.do`; a list of patterns is supported) is served, while Spring MVC paths outside those patterns remain reachable. The engine's request processing mapping SHALL recognize every configured pattern and use the same suffix or path-mapping semantics as the servlet registration.

#### Scenario: Default mapping
- **WHEN** the application does not configure a mapping pattern
- **THEN** requests to `/x.do` are handled by the action with `path="/x"`, and requests to paths outside the mapping remain available to Spring MVC

#### Scenario: Path-mapped mapping via the property
- **WHEN** `spring.struts1.mapping.url-pattern=/action/*` and a request to `/action/x` arrives
- **THEN** the request is handled by the action with `path="/x"`

#### Scenario: Multiple patterns
- **WHEN** `spring.struts1.mapping.url-pattern` contains `*.do` and `/action/*`
- **THEN** both `/x.do` and `/action/x` reach the action with `path="/x"`

#### Scenario: Spring MVC outside the mapping
- **WHEN** the application has a REST controller at `/api/ping` and the Struts patterns do not match `/api/ping`
- **THEN** the REST controller handles the request
