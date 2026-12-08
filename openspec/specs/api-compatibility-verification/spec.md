# api-compatibility-verification Specification

## Purpose

Makes the drop-in compatibility claim measurable: the build compares the published reference API with the bridge artifacts, fails on unintended incompatibilities, and records the evidence in reports and a published coverage matrix.

## Requirements

### Requirement: Automated reference API comparison
The build SHALL compare the public API of the core, taglib, and tiles artifacts with the pinned weblegacy/struts1 reference artifacts, and the core artifact with the reference extras artifact, during `verify`. A binary incompatibility against the reference SHALL fail the build.

#### Scenario: Missing reference API fails verify
- **WHEN** a public class or member present in the reference artifacts is absent from the corresponding bridge artifact
- **THEN** `./mvnw verify` fails with a report naming the missing element

#### Scenario: Complete API passes verify
- **WHEN** every non-excluded reference class and member is present in the bridge artifacts
- **THEN** `./mvnw verify` completes successfully

### Requirement: Reference version is pinned in one place
The comparison SHALL use one pinned reference version, and changing that version SHALL update every comparison without editing module build files.

#### Scenario: Reference version update
- **WHEN** the pinned reference version property changes
- **THEN** every module comparison uses the new version and no separate per-module version remains

### Requirement: Public API comparison scope
The comparison SHALL use the public API surface; protected implementation internals are not part of this gate.

#### Scenario: Protected implementation detail does not fail the gate
- **WHEN** a protected field or implementation superclass differs from the reference while the public surface remains compatible
- **THEN** the public API comparison passes

### Requirement: Documented exclusion policy
Every intentional difference from the reference SHALL be declared in one shared exclusion configuration, and each exclusion SHALL carry a written rationale.

#### Scenario: Unexplained exclusion is rejected
- **WHEN** a new reference class is missing and no documented exclusion covers it
- **THEN** the comparison fails and the report identifies the class

### Requirement: Permitted exclusions
Only the intentionally out-of-scope surface SHALL be excluded: `org.apache.struts.chain.*`, `org.apache.struts.dispatcher.*`, `TilesPreProcessor`, `ActionServlet#initChain()`, and members whose signatures use a commons-chain `ActionContext`.

#### Scenario: Out-of-scope package is excluded
- **WHEN** the comparison runs against the reference core artifact
- **THEN** classes in `org.apache.struts.chain.*` and `org.apache.struts.dispatcher.*` are excluded and do not fail the build

### Requirement: Reports and coverage matrix
Each comparison SHALL produce a machine-readable and a human-readable report in the module build output. CI SHALL save those reports. The migration guide SHALL publish a coverage matrix that lists each reference area, its bridge status, and the evidence that proves it.

#### Scenario: Reports exist after a run
- **WHEN** `./mvnw verify` runs, passing or failing
- **THEN** the API comparison reports exist in the build output of every compared module

#### Scenario: CI keeps reports
- **WHEN** the CI verification job completes, passing or failing
- **THEN** the API comparison reports are available as a run artifact

#### Scenario: Matrix covers the reference surface
- **WHEN** a reader opens the coverage matrix in the migration guide
- **THEN** every reference module and package family is listed with a status and a pointer to its evidence

### Requirement: Local reproducibility
A developer SHALL be able to run the comparison on a clean checkout using the Maven wrapper alone, with the reference artifacts resolving from the configured repository and no additional setup.

#### Scenario: Fresh clone comparison
- **WHEN** a developer clones the repository and runs `./mvnw verify`
- **THEN** the comparisons execute with the repository-provided configuration and pinned reference artifacts
