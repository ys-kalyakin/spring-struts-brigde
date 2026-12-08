# Spec Delta

## ADDED Requirements

### Requirement: Manual configuration resolves the servlet mapping
A manually imported engine configuration SHALL apply the first pattern from `spring.struts1.mapping.url-pattern` to the Struts handler mapping and SHALL default to `*.do` when the property is absent. This SHALL match the starter's behavior.

#### Scenario: Property applies in manual mode
- **WHEN** an application imports `StrutsEngineConfiguration` and sets `spring.struts1.mapping.url-pattern=/action/*` without the starter
- **THEN** the Struts handler mapping routes with `/action/*`

#### Scenario: Default without the property
- **WHEN** an application imports `StrutsEngineConfiguration` without the mapping property
- **THEN** the Struts handler mapping uses `*.do`

### Requirement: Unmatched action path is reported
When a request path matches the configured servlet mapping but no action mapping exists, the handler mapping SHALL log a WARN once per mapping instance with the request path and the servlet mapping; later misses SHALL remain at DEBUG.

#### Scenario: First unmatched action path warns
- **WHEN** a request `GET /Missing.do` matches `*.do` but no action mapping `/Missing` exists
- **THEN** a WARN record names `/Missing.do` and `*.do`

#### Scenario: Repeated misses stay quiet
- **WHEN** another request to the same unmatched path or another unmatched action path arrives
- **THEN** no additional WARN record is emitted by that mapping instance
