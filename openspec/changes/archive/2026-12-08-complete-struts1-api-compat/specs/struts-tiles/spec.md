# Spec Delta

## ADDED Requirements

### Requirement: Tiles compatibility classes
The Tiles artifact SHALL provide `TilesRequestProcessor` and `RedeployableActionServlet` with the reference public types. `TilesRequestProcessor` SHALL be accepted as `processorClass` and select the built-in Tiles lifecycle.

#### Scenario: Existing Tiles code compiles
- **WHEN** application code imports or subclasses the listed Tiles types
- **THEN** the code compiles against the replacement artifact

#### Scenario: Tiles processor class starts
- **WHEN** a module declares `processorClass="org.apache.struts.tiles.TilesRequestProcessor"`
- **THEN** the module starts and uses the built-in Tiles forward behavior

#### Scenario: Redeployable servlet type
- **WHEN** application code references `RedeployableActionServlet`
- **THEN** the reference servlet type is available
