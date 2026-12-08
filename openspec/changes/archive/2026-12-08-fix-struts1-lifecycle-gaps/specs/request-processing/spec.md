# Spec Delta

## ADDED Requirements

### Requirement: Role-based action authorization
An action mapping with `roles` SHALL run only when `HttpServletRequest.isUserInRole` returns true for at least one listed role. Otherwise the engine SHALL respond 403 and SHALL NOT populate the form, validate, or execute the action.

#### Scenario: Authorized role proceeds
- **WHEN** a request targets a mapping with `roles="admin,editor"` and the user has the `editor` role
- **THEN** the action executes

#### Scenario: Missing role is denied
- **WHEN** a request targets a mapping with `roles="admin"` and the user has no `admin` role
- **THEN** the client receives 403 and the action is not invoked

#### Scenario: Mapping without roles proceeds
- **WHEN** a request targets a mapping with no `roles` attribute
- **THEN** the action executes normally

### Requirement: Unknown action mapping fallback
When no exact or wildcard action mapping matches the request path, the engine SHALL select the module's mapping with `unknown="true"`, if one exists. Without an unknown mapping the engine SHALL return 404.

#### Scenario: Unknown mapping handles an unmatched path
- **WHEN** a request `GET /anything.do` arrives, no mapping `/anything` exists, and the module declares a mapping with `unknown="true"`
- **THEN** that unknown mapping processes the request

#### Scenario: No unknown mapping returns 404
- **WHEN** a request matches no action mapping and the module declares no `unknown="true"` mapping
- **THEN** the client receives 404

### Requirement: Cancel handling honors the mapping
A request carrying the cancel parameter SHALL skip form validation only when the mapping declares `cancellable="true"`. A cancel request on a non-cancellable mapping SHALL raise `InvalidCancelException` and SHALL NOT execute the action unless a declared exception handler handles it.

#### Scenario: Cancellable mapping skips validation
- **WHEN** a request contains the cancel parameter and the mapping declares `cancellable="true"` with validation enabled
- **THEN** form validation is skipped and the action executes

#### Scenario: Non-cancellable mapping rejects cancel
- **WHEN** a request contains the cancel parameter and the mapping does not declare `cancellable="true"`
- **THEN** processing fails with `InvalidCancelException` and the action is not invoked

#### Scenario: Ordinary request still validates
- **WHEN** a request contains no cancel parameter
- **THEN** the configured validation runs normally

### Requirement: Action-level populate and reset selectors
The `populate` and `reset` attributes SHALL control form population and reset using the reference event names `all`, `none`, `request`, `forward`, `include`, `chain`, and `cancel`. An absent attribute SHALL default to `all`.

#### Scenario: Reset only on an ordinary request
- **WHEN** a mapping declares `reset="request"` and an ordinary client request arrives
- **THEN** the form is reset before population

#### Scenario: Populate disabled
- **WHEN** a mapping declares `populate="none"`
- **THEN** request values are not written into the form

#### Scenario: Default selectors keep classic behavior
- **WHEN** a mapping declares neither `populate` nor `reset`
- **THEN** the form is reset and populated as before

### Requirement: Session-cached messages are cleared after access
Before routing a request, the engine SHALL remove session-scoped `ActionMessages` stored under `Globals.MESSAGE_KEY` and `Globals.ERROR_KEY` once those messages have been accessed.

#### Scenario: Accessed messages are removed
- **WHEN** a session holds messages under `Globals.MESSAGE_KEY` and a previous page has accessed them
- **THEN** the next request removes that session attribute

#### Scenario: Unaccessed messages remain
- **WHEN** a session holds messages that no page has accessed
- **THEN** the messages remain available for the next render

### Requirement: Session form reuse checks compatibility
A session-scoped form SHALL be reused only when the stored instance is compatible with the current form-bean configuration. Otherwise the engine SHALL create and store a new instance.

#### Scenario: Compatible form is reused
- **WHEN** the session holds a form instance of the configured type
- **THEN** the engine reuses it

#### Scenario: Incompatible form is replaced
- **WHEN** the session attribute holds a form instance that does not match the configured form type
- **THEN** the engine creates and stores a new instance

### Requirement: Request processor lifecycle hooks
The engine's request processor base type SHALL expose protected hooks for role authorization, action creation, cached-message cleanup, mapping forward, and mapping include, in addition to the existing pipeline hooks.

#### Scenario: Custom role hook
- **WHEN** a custom processor overrides the role authorization hook and denies a request
- **THEN** the action is not invoked

#### Scenario: Custom action creation
- **WHEN** a custom processor overrides action creation
- **THEN** the engine invokes the custom implementation instead of the default resolution

## MODIFIED Requirements

### Requirement: Unregistered path returns 404
A request to a path with no registered mapping and no matching unknown mapping SHALL produce a 404 response.

#### Scenario: Unknown action
- **WHEN** a request `GET /Nope.do` arrives, the mapping `/Nope` is not registered, and the module has no `unknown="true"` mapping
- **THEN** the client receives a 404 response
