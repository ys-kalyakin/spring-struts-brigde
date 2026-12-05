# Spec Delta

## REMOVED Requirements

### Requirement: Startup failure on an unsupported processor class

**Reason**: Custom request processors are now supported through the engine's public request processor base type, so a custom class is no longer unsupported by definition.

**Migration**: Port the custom processor to extend the engine's request processor base type. Validation still fails startup for classes that cannot be loaded or do not extend that type.

## ADDED Requirements

### Requirement: Startup validation of the request processor class

At startup, each module's `processorClass` SHALL be validated. An empty value, the classic default class, and the Tiles processor class SHALL select the built-in lifecycle. Any other value SHALL name a class that loads and extends the engine's public request processor base type; otherwise startup SHALL fail with an error naming the property, the value, the module prefix, and the required base type.

#### Scenario: Custom processor subclass starts

- **WHEN** a module declares a `processorClass` whose class extends the engine's request processor base type
- **THEN** the module starts and the class is used as that module's request processor

#### Scenario: Unloadable processor class fails startup

- **WHEN** a module declares a `processorClass` that cannot be loaded
- **THEN** startup fails with an error naming `processorClass`, the value, the module prefix, and the required base type

#### Scenario: Incompatible processor class fails startup

- **WHEN** a module declares a `processorClass` that loads but does not extend the engine's request processor base type
- **THEN** startup fails with an error naming `processorClass`, the value, the module prefix, and the required base type

#### Scenario: Built-in processor classes start

- **WHEN** a module declares the classic default processor class or the Tiles processor class
- **THEN** the module starts without errors and uses the built-in lifecycle

#### Scenario: Empty and absent processor class start

- **WHEN** a module declares `<controller/>` without `processorClass`, or declares `processorClass=""`
- **THEN** the built-in lifecycle applies and the module starts without errors
