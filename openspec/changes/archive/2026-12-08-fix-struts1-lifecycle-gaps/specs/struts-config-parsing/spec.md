# Spec Delta

## ADDED Requirements

### Requirement: Action lifecycle attributes are parsed
The parser SHALL read the action attributes `singleton`, `populate`, `reset`, and `dispatcher` and expose them through the action configuration. Absent values SHALL use the classic defaults: `singleton="true"`, `populate="all"`, `reset="all"`, and no custom dispatcher.

#### Scenario: Explicit lifecycle attributes
- **WHEN** a mapping declares `singleton="false"`, `populate="request"`, `reset="cancel"`, and `dispatcher="com.example.CustomDispatcher"`
- **THEN** the action configuration exposes those values, selector arrays, and the dispatcher class

#### Scenario: Defaults apply
- **WHEN** a mapping declares none of the lifecycle attributes
- **THEN** the action configuration reports singleton mode, the `all` selector for populate and reset, and no custom dispatcher

### Requirement: Unsupported action chain settings fail startup
An action-level `catalog` or `command` value other than the classic defaults SHALL fail application startup with an error naming the property, the value, and the action path.

#### Scenario: Custom action command fails startup
- **WHEN** a mapping declares `command="custom-chain"`
- **THEN** startup fails and the error names `command`, `custom-chain`, and the action path

#### Scenario: Classic action chain values start
- **WHEN** a mapping declares `catalog="struts"` and `command="servlet-standard"`
- **THEN** the application starts

### Requirement: Unavailable custom dispatcher fails startup
A non-default action-level `dispatcher` class SHALL fail application startup with an actionable error while the engine has no dispatcher implementation for it, instead of being silently ignored.

#### Scenario: Custom dispatcher without an implementation fails
- **WHEN** a mapping declares `dispatcher="com.example.CustomDispatcher"` and the engine cannot provide that dispatcher
- **THEN** startup fails and the error names `dispatcher`, the class, and the action path

#### Scenario: Absent dispatcher starts
- **WHEN** a mapping declares no `dispatcher` attribute
- **THEN** the application starts and the built-in dispatch behavior remains available

