# Spec Delta

## ADDED Requirements

### Requirement: Every configured servlet mapping is honored
The engine SHALL route actions for every pattern in the configured servlet mapping list, stripping the matching suffix or path prefix per request. A request that matches no configured pattern SHALL remain available to other Spring MVC handlers.

#### Scenario: Extension and path mappings together
- **WHEN** the configured patterns are `*.do` and `/action/*`, and requests `GET /Welcome.do` and `GET /action/Welcome` arrive
- **THEN** both requests are handled by the action mapping `path="/Welcome"`

#### Scenario: Non-Struts path stays outside
- **WHEN** the configured patterns are `*.do` and `/action/*`, and a request `GET /api/ping` arrives
- **THEN** the engine does not claim the request and the Spring MVC controller handles it

#### Scenario: Module prefix with a path mapping
- **WHEN** the module `/admin` is registered, the pattern is `/action/*`, and `GET /action/admin/report` arrives
- **THEN** the request is handled by the `/report` mapping of the `/admin` module
