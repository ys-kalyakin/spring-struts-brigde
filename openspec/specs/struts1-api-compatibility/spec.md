# struts1-api-compatibility Specification

## Purpose
Preserves the public Struts 1 API surface so existing application code compiles and runs against the replacement artifacts without source changes.

## Requirements

### Requirement: Action convenience API
The `Action` base type SHALL provide the reference convenience API: `addErrors`, `addMessages`, `generateToken`, `getErrors`, `getMessages`, `setLocale`, the `LOGIN` constant, and the non-abstract `execute(ServletRequest, ServletResponse)` overload.

#### Scenario: Existing action code compiles
- **WHEN** an action calls `addErrors(request, errors)` and `generateToken(request)`
- **THEN** the code compiles and the errors are added to the request

#### Scenario: Existing errors are merged
- **WHEN** the request already holds errors and the action calls `addErrors` with more
- **THEN** both sets are available under `Globals.ERROR_KEY`

#### Scenario: Locale helper
- **WHEN** an action calls `setLocale(request, Locale.GERMANY)`
- **THEN** the session locale used by message resources is `de_DE`

### Requirement: ActionMessages and ActionErrors copy API
`ActionMessages` and `ActionErrors` SHALL provide copy constructors that preserve all messages. `ActionMessages` SHALL expose the protected `ActionMessageItem` type with the reference accessors.

#### Scenario: Copy preserves messages
- **WHEN** an `ActionMessages` instance is copied with `new ActionMessages(original)`
- **THEN** the copy has the same size and messages as the original

#### Scenario: Errors copy preserves properties
- **WHEN** an `ActionErrors` instance with property-specific errors is copied
- **THEN** the copy exposes the same property names and messages

### Requirement: RequestUtils URL API
`RequestUtils` SHALL provide `absoluteURL`, `actionURL`, `printableURL`, and `serverURL` with the reference behavior.

#### Scenario: Absolute URL
- **WHEN** `absoluteURL` is called for a context-relative path
- **THEN** it returns a URL including scheme, server, port, and context path

#### Scenario: Action URL
- **WHEN** `actionURL` is called for a mapping path
- **THEN** it returns the URL with the configured servlet mapping and module prefix

#### Scenario: Server URL
- **WHEN** `serverURL` is called for a request
- **THEN** it returns the scheme, server, and port

### Requirement: Public compatibility classes
The core artifact SHALL provide the reference public types `ImageButtonBean`, `Constants`, `ConfigHelper`, `ConfigHelperInterface`, `ModuleConfigPostProcessor`, `ServletContextWriter`, `ForwardingActionForward`, `RedirectingActionForward`, `RequestActionMapping`, and `SessionActionMapping`.

#### Scenario: Existing imports compile
- **WHEN** application code imports the listed types and uses their reference constructors and methods
- **THEN** the code compiles against the replacement artifact

#### Scenario: Forwarding action forward redirects
- **WHEN** a `ForwardingActionForward` is used as a forward
- **THEN** it carries the reference forwarding semantics

#### Scenario: Redirecting action forward redirects
- **WHEN** a `RedirectingActionForward` is used as a forward
- **THEN** it carries the reference redirect semantics

### Requirement: Configuration and utility API completion
`ActionConfig`, `FormBeanConfig`, `ModuleConfig`, `PropertyMessageResources`, and `Globals` SHALL expose the remaining reference public members, including chain settings, dynamic/restricted form accessors, `ModuleConfig.setPrefix`, message-resource mode/loading hooks, and the missing `Globals` constants.

#### Scenario: Chain settings are readable
- **WHEN** application code reads or sets `catalog` and `command` on an action or forward configuration
- **THEN** the values are preserved

#### Scenario: Dynamic form accessors
- **WHEN** application code calls `getDynamic`, `isRestricted`, or `setRestricted` on a form-bean configuration
- **THEN** the reference behavior is available

#### Scenario: Globals constants compile
- **WHEN** application code references `Globals.CHAIN_KEY` or `Globals.REQUEST_PROCESSOR_KEY`
- **THEN** the code compiles

### Requirement: Image button form population
A form property of type `ImageButtonBean` SHALL be populated from `image.x` and `image.y` request parameters. `isSelected` SHALL reflect whether the image button was submitted.

#### Scenario: Submitted coordinates
- **WHEN** a request contains `image.x=10` and `image.y=20`
- **THEN** the form's `ImageButtonBean` has `x=10`, `y=20`, and `isSelected` is true

#### Scenario: Not submitted
- **WHEN** a request contains no image coordinates
- **THEN** `isSelected` is false
