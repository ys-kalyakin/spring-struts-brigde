# Spec Delta

## ADDED Requirements

### Requirement: Struts source joins an existing parent chain
When the application `MessageSource` already has a parent, the engine SHALL add the Struts source to that chain instead of leaving the existing parent unchanged. Struts keys SHALL remain resolvable through the application source.

#### Scenario: Existing parent is preserved
- **WHEN** the application source has a parent and the Struts source is available
- **THEN** resolving an application key still reaches the existing parent

#### Scenario: Struts keys are reachable
- **WHEN** the application source has a parent and a key exists only in the Struts bundle
- **THEN** the application source resolves the Struts key

#### Scenario: No parent
- **WHEN** the application source has no parent
- **THEN** the Struts source becomes its parent as before
