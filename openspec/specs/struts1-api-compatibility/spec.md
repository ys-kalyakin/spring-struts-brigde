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

### Requirement: URL case-sensitivity configuration
The core artifact SHALL provide `org.apache.struts.Constants` with `STRUTS_URL_CASESENSITIVE`, and a module configured with the property value `false` SHALL resolve action paths case-insensitively. Without the property, action paths SHALL remain case-sensitive.

#### Scenario: Case-insensitive action lookup
- **WHEN** a module sets `struts.url.caseSensitive` to `false` and registers the action path `/Welcome`
- **THEN** a lookup for `/welcome` returns the same action configuration

#### Scenario: Default remains case-sensitive
- **WHEN** the property is absent and the action path `/Welcome` is registered
- **THEN** a lookup for `/welcome` returns no action configuration

### Requirement: Application class loading API
`RequestUtils` SHALL provide `applicationClass(String, ClassLoader)` with the reference behavior: a supplied class loader is used directly, and a null loader falls back to the thread context class loader and then to the utility class loader.

#### Scenario: Explicit class loader is honored
- **WHEN** application code calls `applicationClass(name, loader)` with a loader that can resolve the class
- **THEN** the class is loaded through that loader

#### Scenario: Null class loader uses the context loader
- **WHEN** application code calls `applicationClass(name, null)` and the thread context class loader can resolve the class
- **THEN** the class is loaded through the thread context class loader

### Requirement: Classic servlet configuration hooks
`ActionServlet` SHALL expose the reference protected hooks `initConfigDigester()` and `splitAndResolvePaths(String)` and SHALL use them while parsing module configuration, so a subclass can customize the digester or the resource resolution. `initChain()` is outside the compatibility surface because commons-chain is intentionally out of scope.

#### Scenario: Custom digester participates in parsing
- **WHEN** an `ActionServlet` subclass overrides `initConfigDigester()` and adds a rule
- **THEN** the rule participates when the module configuration files are parsed

#### Scenario: Multiple paths are resolved
- **WHEN** `splitAndResolvePaths` receives a comma-separated list of configuration resources
- **THEN** it returns the resolved URL of every existing resource and fails for a missing resource

### Requirement: Download action
The core artifact SHALL provide `org.apache.struts.extras.actions.DownloadAction` with the public `StreamInfo`, `FileStreamInfo`, and `ResourceStreamInfo` types. The action SHALL stream the selected content with its content type, close the input stream, and return `null` to indicate that the response is complete.

#### Scenario: File content is streamed
- **WHEN** a `DownloadAction` subclass returns a file stream info for a file
- **THEN** the response contains the file bytes, the declared content type, and no forward

#### Scenario: Transfer buffer is configurable
- **WHEN** a subclass overrides `getBufferSize()`
- **THEN** the copy operation uses the overridden buffer size and reports the copied byte count

### Requirement: Locale switch action
The core artifact SHALL provide `org.apache.struts.extras.actions.LocaleAction`. It SHALL read `language`, `country`, and `page` from the form, store the resulting locale in the session, and forward to `page` or to the mapping's `success` forward.

#### Scenario: Language and country set the session locale
- **WHEN** the form supplies `language=fr` and `country=FR`
- **THEN** the session locale is `fr_FR`

#### Scenario: Page property controls the forward
- **WHEN** the form supplies a non-empty `page` value
- **THEN** the action returns a forward to that page instead of the `success` forward

### Requirement: Module switch action
The core artifact SHALL provide `org.apache.struts.extras.actions.SwitchAction`. It SHALL select the module named by the `prefix` request parameter, store the selected module configuration on the request, and forward to the module-relative `page` parameter. Missing parameters or an unknown prefix SHALL fail with a servlet exception.

#### Scenario: Module is selected before the forward
- **WHEN** the request supplies a valid `prefix` and `page`
- **THEN** the selected module configuration is on the request and the action forwards to the page

#### Scenario: Missing parameters fail
- **WHEN** the request does not supply both `prefix` and `page`
- **THEN** the action throws a servlet exception instead of forwarding
