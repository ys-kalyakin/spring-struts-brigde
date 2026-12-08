# Spec Delta

## ADDED Requirements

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
