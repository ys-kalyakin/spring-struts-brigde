# Spec Delta

## ADDED Requirements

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
