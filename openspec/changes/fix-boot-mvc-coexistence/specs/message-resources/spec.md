# Spec Delta

## ADDED Requirements

### Requirement: Application MessageSource integration
When the application exposes a Spring `MessageSource`, the engine's `PropertyMessageResources` SHALL resolve messages through it. Without an application source, the bundle's own Spring-backed source SHALL be used.

#### Scenario: Application source supplies a message
- **WHEN** the application defines a `MessageSource` that returns a value for key `custom.key`
- **THEN** `Action.getResources(request).getMessage("custom.key")` returns that value

#### Scenario: Bundle fallback
- **WHEN** the application defines no `MessageSource`
- **THEN** the bundle resolves messages from its configured properties as before

#### Scenario: Locale is passed through
- **WHEN** a request uses locale `ru_RU`
- **THEN** the application `MessageSource` is asked for `ru_RU`, not the JVM default
