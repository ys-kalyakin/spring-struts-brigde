# Spec Delta

## ADDED Requirements

### Requirement: Action scope follows the mapping
An action mapping with `singleton="false"` SHALL be served by a fresh Spring-processed action instance for every request. A mapping with `singleton="true"` or no `singleton` attribute SHALL reuse one action instance per module.

#### Scenario: Non-singleton action gets a fresh instance
- **WHEN** two requests target a mapping with `singleton="false"`
- **THEN** each request receives a different action instance

#### Scenario: Singleton action is reused
- **WHEN** two requests target a mapping with `singleton="true"`
- **THEN** both requests receive the same action instance

#### Scenario: Spring processing still applies
- **WHEN** a non-singleton action declares a Spring dependency
- **THEN** every per-request instance is created through Spring with that dependency injected
