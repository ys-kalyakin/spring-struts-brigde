# request-processing Specification

## Purpose

Routes requests to Struts actions by suffix mapping and reproduces the Struts 1 request lifecycle — populate → validate → execute → forward — with forwards and forms semantics.

## Requirements

### Requirement: Suffix-based action routing
A request to an action SHALL be routed by the path without the suffix: a request to `/x.do` is handled by the mapping with `path="/x"`. The suffix SHALL be configurable; when the configured suffix is changed, routing is performed by it. The mapping SHALL be looked up in the module selected by the prefix of the request path; for a request without a module prefix — in the default module.

#### Scenario: Request with the .do suffix
- **WHEN** a request `GET /Welcome.do` arrives and the configuration registers a mapping `path="/Welcome"`
- **THEN** the request is handled by that mapping

#### Scenario: Configured suffix
- **WHEN** the suffix is configured as `.act` and a request `GET /Welcome.act` arrives
- **THEN** the request is handled by the mapping `path="/Welcome"`

#### Scenario: Request to a module
- **WHEN** a request `GET /exercise/bean-write.do` arrives and the module `/exercise` is registered with a mapping `path="/bean-write"`
- **THEN** the request is handled by the `/bean-write` mapping of the `/exercise` module

### Requirement: Struts routing takes precedence over other Spring MVC handler mappings
When the engine shares a `DispatcherServlet` with other Spring MVC handler mappings, requests matching the configured Struts servlet mapping SHALL be routed to the engine before Spring MVC resource, default-servlet, or controller handler mappings. Paths outside the Struts servlet mapping SHALL remain available to those mappings.

#### Scenario: Action request in an application with REST endpoints
- **WHEN** a `DispatcherServlet` has a REST controller, a `/**` static resource handler, and the engine, and a request `GET /Welcome.do` matches an action mapping `/Welcome`
- **THEN** the request is handled by the Struts action and not by the resource handler

#### Scenario: REST request stays outside the engine
- **WHEN** the same application receives `GET /api/greeting`, which does not match the Struts servlet mapping
- **THEN** the REST controller handles the request and the engine does not claim it

### Requirement: Unregistered path returns 404
A request to a path with no registered mapping SHALL produce a 404 response.

#### Scenario: Unknown action
- **WHEN** a request `GET /Nope.do` arrives and the mapping `/Nope` is not registered
- **THEN** the client receives a 404 response

### Requirement: Form populate from request parameters
If the mapping declares a form, its properties SHALL be populated from request parameters with commons-beanutils semantics, reproduced by the engine on Spring `ConversionService` (conversion rules are defined in the `form-populate` spec); a mapping without a form SHALL be handled without populate. A multipart request SHALL populate the form from the parsed multipart elements (text elements as parameters, files into properties of the matching types) before the action is invoked; parsing behavior and limit-violation handling SHALL conform to the `multipart-upload` spec.

#### Scenario: Parameters populate form properties
- **WHEN** a POST arrives with parameters whose names match the properties of the form declared in the mapping
- **THEN** by the time the action is invoked, the form properties contain the parameter values

#### Scenario: Mapping without a form
- **WHEN** the mapping does not declare the `name` attribute with a form
- **THEN** populate is not performed and the action is invoked immediately

#### Scenario: Multipart request populates a file property
- **WHEN** a POST `multipart/form-data` with a file field arrives at a mapping with a form containing a `FormFile` property
- **THEN** by the time the action is invoked, the property contains the parsed file, and the form's text fields are populated from the multipart elements

### Requirement: Form placement by scope
The form SHALL be placed in the scope given by the mapping's `scope` attribute (request or session), under the form-bean name from the configuration.

#### Scenario: Form in request
- **WHEN** the mapping declares `scope="request"` and the form is created for the request
- **THEN** the form is available to the subsequent page as a request attribute

#### Scenario: Form in session
- **WHEN** the mapping declares `scope="session"` and the form is created for the request
- **THEN** the form is available as a session attribute and persists between requests within the session

### Requirement: Serialized form lifecycle for session-scoped forms
For a session-scoped form, acquiring or creating the session instance, running `reset()`, and populating it (regular or multipart, including multipart handler attachment) SHALL be serialized per session: concurrent requests of one session SHALL NOT interleave these steps, and a concurrent create SHALL NOT replace an instance being populated. Validation and execution SHALL run outside the window (classic shared-state semantics). Request-scope forms SHALL NOT be serialized.

#### Scenario: Concurrent populate of a session-scoped form does not interleave
- **WHEN** two concurrent POST requests of the same session arrive at a mapping with a session-scoped form, and the form's `reset()` and property setters record their calling threads
- **THEN** for each request, reset and populate run atomically with respect to the other request: no setter of one request runs between the reset and the last setter of the other

#### Scenario: Concurrent multipart and regular request on a session form
- **WHEN** a multipart POST and a regular POST of the same session arrive concurrently at mappings sharing a session-scoped form
- **THEN** one request's reset/populate (including multipart parsing and handler attachment) completes before the other's begins, and no request ends up with another request's multipart handler

#### Scenario: Concurrent creation does not double-store
- **WHEN** two concurrent requests of the same session are the first to use a session-scoped form
- **THEN** exactly one instance is created and stored in the session, and both requests proceed with that single instance

#### Scenario: Request-scope forms stay parallel
- **WHEN** two concurrent requests (same or different sessions) arrive at mappings with request-scoped forms
- **THEN** each request populates its own instance without serialization, as before

### Requirement: Validation by the validate flag
With `validate="true"`, form validation SHALL run before the action: detected errors lead to a transition to the `input` page without invoking the action, and the errors SHALL be available in the request. With `validate="false"`, validation SHALL NOT run.

#### Scenario: Validation errors go to input
- **WHEN** the mapping declares `validate="true"` with `input="/pages/Input.jsp"` and the form's validate method returned errors
- **THEN** the action is not invoked, the client receives the `input` page, and the errors are available in the request

#### Scenario: Successful validation
- **WHEN** the mapping declares `validate="true"` and the form's validate returned no errors
- **THEN** the action is invoked after validation

#### Scenario: Validation disabled
- **WHEN** the mapping declares `validate="false"`
- **THEN** the form's validate is not called and the action executes

### Requirement: Action execution and forward
The result of the action's execute method SHALL control the transition: the returned forward is rendered to the client; a mapping with the `forward` or `include` attribute SHALL be handled as a direct transition to the specified resource without invoking the action. A forward whose path matches a tiles-definition name SHALL render the tile definition instead of the JSP path (behavior defined in the `struts-tiles` spec); a path that is not a definition SHALL be handled as a regular forward.

#### Scenario: Forward from execute
- **WHEN** the action's execute returns a forward with `path="/pages/Done.jsp"`
- **THEN** the client receives the content of the resource at that path

#### Scenario: Mapping with a forward attribute
- **WHEN** the mapping declares `path="/Welcome"` with `forward="/pages/Welcome.jsp"` and does not declare an action type
- **THEN** the request is handled by a transition to `/pages/Welcome.jsp` without invoking the action method

#### Scenario: Forward to a tiles-definition
- **WHEN** the action's execute returns a forward whose path matches a definition name from the tiles defs
- **THEN** the client receives the page assembled from that definition

### Requirement: Local forwards take priority over global ones
On a name match, the mapping's local forward SHALL be used instead of a global forward with the same name.

#### Scenario: Forward name conflict
- **WHEN** a global and a local forward are declared with the same name, and the action returns a forward by that name
- **THEN** the local forward's path is used

### Requirement: Redirect and dispatch forwards
A forward with `redirect="true"` SHALL be executed as an HTTP redirect (a new client request); a forward with `redirect="false"` (the default) SHALL be executed as a dispatch within the container in the same request.

#### Scenario: Redirect
- **WHEN** a forward declares `redirect="true"` with the path `/Done.do`
- **THEN** the client receives an HTTP redirect to that path

#### Scenario: Dispatch
- **WHEN** a forward declares `redirect="false"` with the path `/pages/Done.jsp`
- **THEN** the client receives the JSP content in the response of the same request

### Requirement: Redirects with runtime parameters
A redirect forward SHALL support accumulating runtime parameters (`ActionRedirect` semantics). Its path SHALL contain the parameters URL-encoded and an optional anchor, keep any query string already present, and use `&` when appending to it. Repeated parameter names SHALL produce repeated parameters. Constructing one from an existing forward SHALL copy its name, path, module and arbitrary properties and force `redirect=true`.

#### Scenario: Parameters are appended and encoded
- **WHEN** a redirect is created for `/path.do`, and parameters `name=Ivan Petrov` and `id=42` are added
- **THEN** its path is `/path.do?name=Ivan+Petrov&id=42`

#### Scenario: Existing query string is preserved
- **WHEN** the original path is `/path.do?mode=edit`, and a parameter `id=1` is added
- **THEN** the resulting path is `/path.do?mode=edit&id=1`

#### Scenario: Repeated parameter name
- **WHEN** parameters `tag=a` and `tag=b` are added under the same name
- **THEN** the resulting path contains `tag=a&tag=b`

#### Scenario: Anchor is preserved
- **WHEN** a parameter `st=test` and the anchor `top` are set
- **THEN** the resulting path is `/path.do?st=test#top`

#### Scenario: Copying an existing forward
- **WHEN** a redirect is constructed from a forward with path `/path.do?param=param1`, `redirect=false` and an arbitrary property
- **THEN** the redirect keeps the original path and property, has `redirect=true`, and its added parameters are appended after the existing query string

#### Scenario: Request parameters populate the redirect
- **WHEN** `RequestUtils.populate` is called with a request containing single- and multi-valued parameters
- **THEN** every request parameter appears in the redirect path with all of its values

### Requirement: Module selection by request path
The module for handling a request SHALL be selected by path prefix: from the registered modules, the one whose prefix matches the beginning of the path after the context is taken; if there is no match — the default module. The selected module SHALL be available to request processing.

#### Scenario: Module prefix
- **WHEN** the default module and the module `/exercise` are registered, and a request `GET /exercise/html-form.do` arrives
- **THEN** the request is handled in the `/exercise` module: mappings and forms are taken from its configuration

#### Scenario: Path without a module prefix
- **WHEN** the module `/exercise` is registered, and a request `GET /Welcome.do` arrives
- **THEN** the request is handled in the default module

### Requirement: Path-mapped actions
Along with suffix mapping, path-mapped SHALL be supported: with a servlet mapping of the form `/action/*`, a request to `/action/x` is handled by the mapping with `path="/x"` (the `/action` prefix is stripped).

#### Scenario: Request via prefix mapping
- **WHEN** the servlet mapping is configured as `/action/*` and a request `GET /action/Welcome` arrives
- **THEN** the request is handled by the mapping `path="/Welcome"`

### Requirement: Per-module custom request processor

A module MAY declare a custom request processor class in its controller configuration. Requests of that module SHALL be handled by the declared processor instead of the built-in lifecycle. Modules that declare the classic default or Tiles processor class, or declare no class, SHALL keep the built-in lifecycle.

#### Scenario: Custom processor handles the module's requests

- **WHEN** a module declares a custom request processor class and a request is routed to an action of that module
- **THEN** the request is processed by that processor

#### Scenario: Built-in fallback

- **WHEN** a module declares the classic default processor class, the Tiles processor class, or no processor class
- **THEN** the request is processed by the built-in lifecycle with unchanged behavior

#### Scenario: Module isolation

- **WHEN** two modules declare the same custom processor class
- **THEN** each module uses its own processor instance, initialized with that module's configuration

### Requirement: Request processor lifecycle

A custom request processor SHALL be created through Spring with dependency injection and SHALL receive its module configuration before handling requests. Exactly one instance SHALL serve a module, initialized once and used for all of that module's requests. At application shutdown the processor SHALL be destroyed.

#### Scenario: Dependency injection

- **WHEN** a custom processor declares a dependency on a Spring bean
- **THEN** the dependency is injected before the processor handles its first request

#### Scenario: Initialized once per module

- **WHEN** multiple concurrent requests of one module arrive as the first requests
- **THEN** one processor instance is created, initialized exactly once, and shared by those requests

#### Scenario: Destroyed at shutdown

- **WHEN** the application context shuts down
- **THEN** the custom processor's destroy callback is invoked

### Requirement: Request lifecycle hooks

A custom processor SHALL be able to replace the built-in behavior of each request lifecycle stage: preprocess, multipart handling, content type, no-cache headers, locale, form acquisition, populate, validation, action execution, forward processing, and exception handling. A hook that completes the response SHALL stop the pipeline.

#### Scenario: Preprocess short-circuits the request

- **WHEN** a custom processor's preprocess hook writes a response and reports that processing is complete
- **THEN** form population, validation, and action execution do not run for that request

#### Scenario: Custom action execution

- **WHEN** a custom processor overrides action execution
- **THEN** the engine invokes the custom implementation instead of the built-in action invocation, and its result is processed as an ordinary action outcome

#### Scenario: Custom exception handling

- **WHEN** the action pipeline throws an exception and the custom processor overrides exception handling
- **THEN** the custom implementation handles the exception instead of the built-in declarative exception handling

### Requirement: Spring MVC interceptors apply to action requests

When the engine runs under a Spring MVC `DispatcherServlet`, `HandlerInterceptor`s registered for Spring MVC, including `MappedInterceptor`s created by `WebMvcConfigurer.addInterceptors`, SHALL apply to requests routed to Struts actions. Path patterns and registration order SHALL be preserved, and no interceptor SHALL run twice.

#### Scenario: Boot interceptor wraps an action

- **WHEN** a Spring Boot application registers a `HandlerInterceptor` through `WebMvcConfigurer.addInterceptors` and a request `GET /Welcome.do` is handled by a Struts action
- **THEN** `preHandle`, `postHandle`, and `afterCompletion` run for that request

#### Scenario: Interceptor path patterns are honored

- **WHEN** the interceptor is registered with the path pattern `/api/**` and the request `GET /Welcome.do` is handled by a Struts action
- **THEN** the interceptor does not run for that request

#### Scenario: No duplicate execution

- **WHEN** an interceptor is also detected as a `MappedInterceptor` bean by the Struts handler mapping
- **THEN** it runs at most once for the request

### Requirement: Startup reports the effective Struts mapping

The Struts handler mapping SHALL report the effective servlet mapping at INFO when it initializes, and SHALL log a WARN when the servlet mapping is null and action routing is disabled.

#### Scenario: Successful initialization

- **WHEN** the handler mapping initializes with the servlet mapping `*.do`
- **THEN** an INFO record names `*.do`

#### Scenario: Null servlet mapping

- **WHEN** the handler mapping is configured with a null servlet mapping
- **THEN** a WARN record states that action requests will not be routed

### Requirement: Manual configuration resolves the servlet mapping
A manually imported engine configuration SHALL apply the first pattern from `spring.struts1.mapping.url-pattern` to the Struts handler mapping and SHALL default to `*.do` when the property is absent. This SHALL match the starter's behavior.

#### Scenario: Property applies in manual mode
- **WHEN** an application imports `StrutsEngineConfiguration` and sets `spring.struts1.mapping.url-pattern=/action/*` without the starter
- **THEN** the Struts handler mapping routes with `/action/*`

#### Scenario: Default without the property
- **WHEN** an application imports `StrutsEngineConfiguration` without the mapping property
- **THEN** the Struts handler mapping uses `*.do`

### Requirement: Unmatched action path is reported
When a request path matches the configured servlet mapping but no action mapping exists, the handler mapping SHALL log a WARN once per mapping instance with the request path and the servlet mapping; later misses SHALL remain at DEBUG.

#### Scenario: First unmatched action path warns
- **WHEN** a request `GET /Missing.do` matches `*.do` but no action mapping `/Missing` exists
- **THEN** a WARN record names `/Missing.do` and `*.do`

#### Scenario: Repeated misses stay quiet
- **WHEN** another request to the same unmatched path or another unmatched action path arrives
- **THEN** no additional WARN record is emitted by that mapping instance
