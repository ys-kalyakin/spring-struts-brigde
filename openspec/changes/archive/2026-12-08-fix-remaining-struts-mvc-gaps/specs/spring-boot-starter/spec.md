# Spec Delta

## ADDED Requirements

### Requirement: Default request processor property
The starter SHALL accept `spring.struts1.request-processor` as the default request processor class for modules that do not declare an explicit custom `processorClass` in their configuration. An explicit module value SHALL take precedence.

#### Scenario: Property applies to an unconfigured module
- **WHEN** the application sets `spring.struts1.request-processor=com.example.AuditProcessor` and a module's configuration leaves `processorClass` at the built-in default
- **THEN** that module uses `com.example.AuditProcessor` as its request processor

#### Scenario: Explicit module value wins
- **WHEN** the property is set and a module declares its own `processorClass` in `struts-config.xml`
- **THEN** the module keeps its declared class

### Requirement: Startup reports the front servlet
The starter SHALL log the registered front servlet name and the Struts URL patterns it serves at INFO during startup.

#### Scenario: Front servlet is reported
- **WHEN** the starter registers the front servlet with `spring.struts1.mapping.url-pattern=*.do`
- **THEN** an INFO record names the servlet and the `*.do` pattern
