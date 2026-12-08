# message-resources Specification

## Purpose

Gives the application access to messages by key with Struts 1 semantics: resources from `<message-resources>`, the locale from the session, and the signature format for missing keys.

## Requirements

### Requirement: Loading message-resources
Elements `<message-resources>` from the configuration SHALL be loaded at startup; resources declared without the `key` attribute SHALL be available as the default resources, and those declared with a `key` SHALL be available under that key.

#### Scenario: Default resources
- **WHEN** the configuration declares `<message-resources parameter="MessageResources"/>`
- **THEN** the `MessageResources` bundle is loaded and available to the application as the default resources

#### Scenario: Named bundle
- **WHEN** the configuration declares `<message-resources key="alternate" parameter="AlternateResources"/>`
- **THEN** the `AlternateResources` bundle is available under the key `alternate`

### Requirement: Message by key with the locale from the session
Retrieving a message SHALL take into account the locale stored in the session (session key `org.apache.struts.action.LOCALE`); if the session has no locale, the request locale SHALL be used.

#### Scenario: Locale from the session
- **WHEN** the locale `ru_RU` is stored in the session, and the bundle has an entry for that locale
- **THEN** the message for the key is returned in the `ru_RU` locale variant

#### Scenario: Locale not set
- **WHEN** no locale is set in the session
- **THEN** the message is returned for the request locale

### Requirement: Missing key format
A message for a key missing from the bundle SHALL be returned in the format `???<locale>.<key>???` (for example, `???ru_RU.welcome.missing???`).

#### Scenario: Missing key
- **WHEN** a key that is not present in the bundle is requested, with locale `ru_RU`
- **THEN** the string `???ru_RU.<key>???` is returned instead of an exception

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

### Requirement: Struts source joins an existing parent chain
When the application `MessageSource` already has a parent, the engine SHALL add the Struts source to that chain instead of leaving the existing parent unchanged. Struts keys SHALL remain resolvable through the application source.

#### Scenario: Existing parent is preserved
- **WHEN** the application source has a parent and the Struts source is available
- **THEN** resolving an application key still reaches the existing parent

#### Scenario: Struts keys are reachable
- **WHEN** the application source has a parent and a key exists only in the Struts bundle
- **THEN** the application source resolves the Struts key

#### Scenario: No parent
- **WHEN** the application source has no parent
- **THEN** the Struts source becomes its parent as before
