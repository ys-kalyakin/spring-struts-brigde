# Spec Delta

## ADDED Requirements

### Requirement: Application beans are not reconfigured
The Boot engine configurer SHALL configure only engine-owned `ServletConfigAware` beans. An application bean implementing the same interface SHALL keep the `ServletConfig` supplied by the application or container.

#### Scenario: Application bean keeps its own config
- **WHEN** an application bean implements `ServletConfigAware` and has its own `ServletConfig`
- **THEN** the engine configurer leaves that bean unchanged

#### Scenario: Engine beans still receive the adapter
- **WHEN** the engine registrar and initializer beans are initialized
- **THEN** they receive the `EnvironmentServletConfig` adapter as before

### Requirement: Shared instance resolver
The classic `ActionServlet` SHALL use the `StrutsInstanceResolver` supplied by the engine configuration. It SHALL create a resolver itself only when none was supplied.

#### Scenario: Injected resolver is used
- **WHEN** the Spring configuration supplies a resolver to `ActionServlet`
- **THEN** the servlet's request-processor registry uses that instance

#### Scenario: Standalone servlet still works
- **WHEN** `ActionServlet` is created without a Spring configuration
- **THEN** it creates a fallback resolver and classic mode keeps working
