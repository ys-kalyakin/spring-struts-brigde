# Proposal

## Why

The project promises that replacing the dependency keeps existing Struts 1 application code compiling, but several public classes and methods are missing. Common action code (`addErrors`, `generateToken`, message helpers), custom servlets, custom request processors, image buttons and utility classes cannot be compiled against the current artifacts. The gap is large enough that the compatibility claim needs a dedicated API-completion change.

## What Changes

- Complete the `org.apache.struts.action.Action` API: `addErrors`, `addMessages`, `generateToken`, `getErrors`, `getMessages`, `setLocale`, `LOGIN`, `saveMessages(HttpSession, ...)`, and the non-abstract `execute(ServletRequest, ServletResponse)` overload.
- Complete `ActionMessages`/`ActionErrors` with copy constructors and the protected `ActionMessageItem` surface.
- Complete `RequestUtils` with the URL and request-state helpers used by custom tags and actions.
- Complete `ActionConfig`, `FormBeanConfig`, `ModuleConfig`, `PropertyMessageResources`, and `Globals` with the remaining public members.
- Add the missing public classes: `ImageButtonBean`, `Constants`, `ConfigHelper`, `ConfigHelperInterface`, `ModuleConfigPostProcessor`, `ServletContextWriter`, `ForwardingActionForward`, `RedirectingActionForward`, `RequestActionMapping`, and `SessionActionMapping`.
- Restore `org.apache.struts.action.RequestProcessor` as a compatibility base class and add the classic lifecycle hooks that can be supported by the engine.
- Complete `ActionServlet`'s classic API (`process`, `doGet`, `doPost`, `getRequestProcessor`, module init hooks) and support a classic web.xml deployment mode in addition to the Boot facade.
- Add the missing Tiles compatibility classes: `TilesRequestProcessor` and `RedeployableActionServlet`.
- Add a compile-compatibility test fixture that exercises the completed public API, plus behavior tests for the new methods.
- Document which reference modules remain intentionally out of scope (`strutsel`, scripting, faces, Tiles 2).

## Capabilities

### New Capabilities

- `struts1-api-compatibility`: the public `org.apache.struts.*` API surface that existing Struts 1 application code compiles against, including the completed action, message, utility, configuration and compatibility classes.

### Modified Capabilities

- `action-servlet-facade`: classic `ActionServlet` request API and web.xml deployment mode.
- `request-processing`: classic `org.apache.struts.action.RequestProcessor` base class and supported lifecycle hooks.
- `struts-tiles`: missing Tiles compatibility classes.

## Impact

- `spring-struts1-core`: `Action`, `ActionMessages`, `ActionErrors`, `ActionServlet`, `RequestProcessor`, `RequestUtils`, config classes, utility classes.
- `spring-struts1-tiles`: two compatibility classes.
- `spring-struts1-taglib`: `ImageButtonBean`-based image tag behavior.
- `spring-struts1-apps`: compile fixtures and integration coverage for classic code patterns.
- Documentation: compatibility matrix, migration guide, modules page.
- No new runtime dependencies.
