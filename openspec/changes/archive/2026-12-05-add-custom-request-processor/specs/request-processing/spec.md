# Spec Delta

## ADDED Requirements

### Requirement: Per-module custom request processor

A module MAY declare a custom request processor class in its controller configuration. Requests of that module SHALL be handled by the declared processor instead of the built-in lifecycle. Modules that declare the classic default or Tiles processor class, or declare no class, SHALL keep the built-in lifecycle.

#### Scenario: Custom processor handles the module's requests

- **WHEN** a module declares a custom request processor class and a request is routed to an action of that module
- **THEN** the request is processed by that processor

#### Scenario: Built-in fallback

- **WHEN** a module declares the classic default processor class, the Tiles processor class, or no processor class
- **THEN** the request is processed by the built-in lifecycle with unchanged behavior

#### Scenario: Module isolation

- **WHEN** two modules declare the same custom processor class
- **THEN** each module uses its own processor instance, initialized with that module's configuration

### Requirement: Request processor lifecycle

A custom request processor SHALL be created through Spring with dependency injection and SHALL receive its module configuration before handling requests. Exactly one instance SHALL serve a module, initialized once and used for all of that module's requests. At application shutdown the processor SHALL be destroyed.

#### Scenario: Dependency injection

- **WHEN** a custom processor declares a dependency on a Spring bean
- **THEN** the dependency is injected before the processor handles its first request

#### Scenario: Initialized once per module

- **WHEN** multiple concurrent requests of one module arrive as the first requests
- **THEN** one processor instance is created, initialized exactly once, and shared by those requests

#### Scenario: Destroyed at shutdown

- **WHEN** the application context shuts down
- **THEN** the custom processor's destroy callback is invoked

### Requirement: Request lifecycle hooks

A custom processor SHALL be able to replace the built-in behavior of each request lifecycle stage: preprocess, multipart handling, content type, no-cache headers, locale, form acquisition, populate, validation, action execution, forward processing, and exception handling. A hook that completes the response SHALL stop the pipeline.

#### Scenario: Preprocess short-circuits the request

- **WHEN** a custom processor's preprocess hook writes a response and reports that processing is complete
- **THEN** form population, validation, and action execution do not run for that request

#### Scenario: Custom action execution

- **WHEN** a custom processor overrides action execution
- **THEN** the engine invokes the custom implementation instead of the built-in action invocation, and its result is processed as an ordinary action outcome

#### Scenario: Custom exception handling

- **WHEN** the action pipeline throws an exception and the custom processor overrides exception handling
- **THEN** the custom implementation handles the exception instead of the built-in declarative exception handling
