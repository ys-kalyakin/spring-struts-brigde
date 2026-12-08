# Spec Delta

## ADDED Requirements

### Requirement: Struts routing takes precedence over other Spring MVC handler mappings
When the engine shares a `DispatcherServlet` with other Spring MVC handler mappings, requests matching the configured Struts servlet mapping SHALL be routed to the engine before Spring MVC resource, default-servlet, or controller handler mappings. Paths outside the Struts servlet mapping SHALL remain available to those mappings.

#### Scenario: Action request in an application with REST endpoints
- **WHEN** a `DispatcherServlet` has a REST controller, a `/**` static resource handler, and the engine, and a request `GET /Welcome.do` matches an action mapping `/Welcome`
- **THEN** the request is handled by the Struts action and not by the resource handler

#### Scenario: REST request stays outside the engine
- **WHEN** the same application receives `GET /api/greeting`, which does not match the Struts servlet mapping
- **THEN** the REST controller handles the request and the engine does not claim it
