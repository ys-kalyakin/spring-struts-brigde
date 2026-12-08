# Spec Delta

## ADDED Requirements

### Requirement: Definition resolver is a managed bean
`TilesPlugin` SHALL register the definition-forward resolver as a bean definition, not as a raw singleton, so the resolver participates in the Spring bean lifecycle.

#### Scenario: Resolver is a bean definition
- **WHEN** the Tiles plugin initializes in a Spring context
- **THEN** the context contains a bean definition for the definition-forward resolver

### Requirement: User resolver wins without duplication
If the application already defines a `DefinitionForwardResolver`, `TilesPlugin` SHALL NOT register another one.

#### Scenario: Custom resolver present
- **WHEN** the application registers its own `DefinitionForwardResolver`
- **THEN** the plugin leaves it as the only resolver in the context

#### Scenario: No custom resolver
- **WHEN** the application defines no `DefinitionForwardResolver`
- **THEN** the plugin registers exactly one definition-forward resolver
