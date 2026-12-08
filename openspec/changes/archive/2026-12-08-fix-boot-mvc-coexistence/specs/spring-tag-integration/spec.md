# Spec Delta

## ADDED Requirements

### Requirement: Spring MessageSource contract
The Struts bundle bridge SHALL follow the Spring `MessageSource` contract: a missing code without a default SHALL raise `NoSuchMessageException`, and a missing code with a default SHALL return that default. The classic `???locale.key???` format SHALL remain available only to Struts tags.

#### Scenario: Missing code without default
- **WHEN** `spring:message` asks for a code absent from the Struts bundle and provides no default
- **THEN** resolution raises `NoSuchMessageException`

#### Scenario: Missing code with default
- **WHEN** `spring:message` asks for a missing code with `text="fallback"`
- **THEN** the page renders `fallback`

#### Scenario: Struts tag keeps classic format
- **WHEN** `bean:message` asks for a missing code
- **THEN** the page renders `???locale.key???`

### Requirement: Boot messageSource coexistence
When the application defines its own Spring `MessageSource`, that source SHALL remain primary. Struts bundles SHALL be reachable without replacing it, so a page can use both application messages and Struts message keys.

#### Scenario: Application messages still work
- **WHEN** Boot registers a `messageSource` from `messages.properties` and a JSP asks for an application key
- **THEN** the application message is returned

#### Scenario: Struts key still works
- **WHEN** the same application asks `spring:message` for a key declared only in the Struts bundle
- **THEN** the Struts message is returned

### Requirement: Named bundles are reachable by key
A bundle declared with a `key` SHALL be reachable through the Spring `MessageSource` under that key, in addition to the default bundle.

#### Scenario: Named bundle lookup
- **WHEN** the configuration declares `<message-resources key="alternate" parameter="AlternateResources"/>`
- **THEN** a `MessageSource` lookup under `alternate` returns its message

### Requirement: Struts locale is visible to Spring
The locale stored in the session under `Globals.LOCALE_KEY` SHALL be used by Spring's `LocaleResolver` and `LocaleContextHolder` for the request, so `spring:message` follows a language change made by Struts.

#### Scenario: Session locale wins
- **WHEN** the session stores `ru_RU` under `Globals.LOCALE_KEY`
- **THEN** `spring:message` resolves with `ru_RU`

#### Scenario: No session locale
- **WHEN** the session has no Struts locale
- **THEN** Spring resolves the request locale as before
