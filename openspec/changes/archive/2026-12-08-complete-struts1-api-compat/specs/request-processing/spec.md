# Spec Delta

## ADDED Requirements

### Requirement: Classic request processor compatibility type
The classic `org.apache.struts.action.RequestProcessor` type SHALL be available as a compatibility base class accepted by `processorClass`. Its supported lifecycle hooks SHALL map to the engine pipeline, and a subclass SHALL receive the same module configuration and servlet context as the engine's processor.

#### Scenario: Existing processor subclass compiles
- **WHEN** application code subclasses the classic `RequestProcessor` and overrides `processPreprocess`
- **THEN** the code compiles against the replacement artifact

#### Scenario: Classic subclass handles requests
- **WHEN** a module declares `processorClass` as a subclass of the classic `RequestProcessor`
- **THEN** the subclass handles that module's requests

#### Scenario: Supported hooks run
- **WHEN** the classic subclass overrides `processRoles` or `processActionCreate`
- **THEN** the override is invoked at the corresponding pipeline stage

#### Scenario: Module configuration is available
- **WHEN** the classic subclass reads its module configuration
- **THEN** it receives the configuration of the module it serves
