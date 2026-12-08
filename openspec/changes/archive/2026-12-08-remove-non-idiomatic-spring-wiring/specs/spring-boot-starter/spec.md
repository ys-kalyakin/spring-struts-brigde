# Spec Delta

## ADDED Requirements

### Requirement: Front servlet honors Boot MVC properties
The starter's front `DispatcherServlet` SHALL apply the Boot `spring.mvc.*` dispatch settings: `dispatch-options-request`, `dispatch-trace-request`, `log-request-details`, and `publish-request-handled-events`.

#### Scenario: Dispatch options and traces
- **WHEN** `spring.mvc.dispatch-options-request` and `spring.mvc.dispatch-trace-request` are true
- **THEN** the front servlet dispatches OPTIONS and TRACE requests

#### Scenario: Request logging and events
- **WHEN** `spring.mvc.log-request-details` is true and `spring.mvc.publish-request-handled-events` is false
- **THEN** the front servlet enables request-detail logging and disables handled-event publishing

### Requirement: Boot registrations take precedence
When the starter registers the request-context filter and the session-form mutex listener as Boot registration beans, the engine initializer SHALL NOT attempt to register them again programmatically.

#### Scenario: Starter registrations are present
- **WHEN** the starter's filter and listener registration beans exist
- **THEN** the initializer skips its late `ServletContext` registrations

#### Scenario: Manual mode still registers
- **WHEN** the engine is imported without the starter registration beans
- **THEN** the initializer registers the filter and listener as a fallback
