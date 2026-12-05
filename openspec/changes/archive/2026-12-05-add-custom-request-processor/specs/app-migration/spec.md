# Spec Delta

## MODIFIED Requirements

### Requirement: Migration guide documents functional limitations

The migration guide SHALL contain a functional limitations section that lists every known piece of controller configuration the engine does not implement (commons-chain settings and the controller buffer size), states for each whether migration fails with an error or proceeds with a warning, and gives the remediation path. Custom request processors SHALL NOT be listed as unimplemented: the guide SHALL document the engine's request processor base type, per-module configuration, the available lifecycle hooks, and the steps for porting a classic processor's logic to it.

#### Scenario: Porting a custom request processor per the guide

- **WHEN** a developer's application declares a custom classic request processor
- **THEN** the guide explains that custom processors are supported by extending the engine's base type, how to configure the class per module, and how to port the classic hook logic

#### Scenario: Limitations are discoverable before migration

- **WHEN** the guide is read before starting a migration
- **THEN** every known unimplemented controller configuration is listed with its treatment (startup error or startup warning), and custom request processors are documented as a supported extension rather than a limitation
