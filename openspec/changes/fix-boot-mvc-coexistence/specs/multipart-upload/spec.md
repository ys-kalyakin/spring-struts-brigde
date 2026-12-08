# Spec Delta

## ADDED Requirements

### Requirement: Mixed Spring MVC and Struts multipart mode
The starter SHALL support a mode in which a user-configured Spring `MultipartResolver` serves Spring MVC multipart requests and the engine adapts the resolved parts for Struts forms. In this mode the engine SHALL NOT re-parse the request, and the resolver's limits SHALL apply to both paths.

#### Scenario: Spring MVC file upload
- **WHEN** a Spring MVC controller accepts a `MultipartFile` and the application configures a Spring `MultipartResolver`
- **THEN** the controller receives the file

#### Scenario: Struts file upload in the same application
- **WHEN** a Struts form declares a `FormFile` property and the same resolver is active
- **THEN** the form receives the adapted file and no second parse occurs

#### Scenario: Resolver limits apply
- **WHEN** the configured Spring resolver rejects a file over its limit
- **THEN** both Spring MVC and Struts requests observe the rejection

### Requirement: Classic multipart remains the default
Without a user-configured `MultipartResolver`, the engine SHALL parse multipart itself and apply the `<controller>` limits. Spring multipart auto-configuration SHALL remain disabled in that mode.

#### Scenario: Default Struts upload
- **WHEN** no user `MultipartResolver` is declared and a file exceeds `maxFileSize`
- **THEN** the engine sets the limit-exceeded attribute instead of returning a container error

#### Scenario: Boot multipart properties do not silently apply
- **WHEN** the application sets Spring multipart properties but declares no resolver
- **THEN** classic Struts parsing remains active
