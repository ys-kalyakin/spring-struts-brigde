# Proposal

## Why

Under the Spring Boot starter the Struts engine only routes the first configured URL pattern, and every Spring MVC path outside that pattern is unreachable: REST controllers, Actuator endpoints and Boot static resources fall through to the container default servlet. The i18n and multipart bridges also stop at the first integration point. A Boot application that mixes Struts pages with modern Spring MVC features is therefore not actually supported.

## What Changes

- Register the front `DispatcherServlet` so Spring MVC, Actuator and static resources outside the Struts mapping remain reachable, while Struts still takes precedence for its own patterns.
- Honor every pattern in `spring.struts1.mapping.url-pattern`, not only the first.
- Make `spring.struts1.*` binding a single source of truth: typed `Struts1Properties` values (including relaxed names and YAML lists) drive both the servlet registration and the handler mapping.
- Make the `MessageResources` → Spring `MessageSource` bridge obey the Spring contract: missing keys throw `NoSuchMessageException`/honor `defaultMessage`, Boot's own `messageSource` coexists instead of replacing the Struts bundle, and named bundles are reachable under their keys.
- Wire the application's Spring `MessageSource` into `PropertyMessageResources` where configured, instead of leaving the `setMessageSource` hook unused.
- Bridge the Struts session locale (`Globals.LOCALE_KEY`) to Spring's `LocaleResolver`/`LocaleContextHolder` so `spring:message` follows a language change made by Struts.
- Define a mixed multipart mode: Spring MVC `MultipartFile` controllers and classic Struts uploads can coexist without silently disabling one side's limits.
- Add Boot-level integration tests for REST, Actuator, static resources, YAML/relaxed properties, i18n and multipart; update the migration and configuration guides.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `spring-boot-starter`: front-servlet registration strategy, all URL patterns, typed/relaxed property binding, and mixed-runtime reachability.
- `request-processing`: multiple servlet mappings and coexistence with other Spring MVC handler mappings.
- `spring-tag-integration`: Spring-compliant `MessageSource` bridge, named bundles, and locale bridge.
- `message-resources`: application `MessageSource` integration and locale resolution.
- `multipart-upload`: coexistence of the classic Struts upload pipeline with a user-configured Spring multipart resolver.

## Impact

- `spring-struts1-starter`: auto-configuration, servlet registration, property binding, multipart guard.
- `spring-struts1-core`: `StrutsHandlerMapping`, `MessageResourcesMessageSource`, `PropertyMessageResources`, locale handling, multipart selection.
- `spring-struts1-taglib`: message/locale behavior used by `spring:message` and Struts tags.
- Tests: Boot server integration tests for REST/Actuator/static, YAML binding, i18n, multipart.
- Documentation: `docs/configuration.md`, `docs/MIGRATION.md`, `docs/getting-started.md`.
- No new dependencies; Actuator is a test-scope dependency only.
