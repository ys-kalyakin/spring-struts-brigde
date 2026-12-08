# Spec Delta

## ADDED Requirements

### Requirement: Saving API compatibility reports
CI SHALL save the API compatibility comparison reports as a run artifact regardless of the build result, including the case where a comparison fails. The saved reports SHALL cover every compared module and SHALL be available for download after the run completes, so an API incompatibility can be diagnosed from the run.

#### Scenario: Successful run with API reports
- **WHEN** all comparisons pass and the build succeeds
- **THEN** the API compatibility reports of all compared modules are available as a run artifact

#### Scenario: API incompatibility failure
- **WHEN** a missing or changed reference API element fails the build in CI
- **THEN** the API compatibility reports are still uploaded and available for diagnostics
