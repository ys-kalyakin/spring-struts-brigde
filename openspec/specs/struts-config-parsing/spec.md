# struts-config-parsing Specification

## Purpose

Reads and merges the configuration from `struts-config.xml` — the engine's primary configuration source: action mappings, forms, forwards, exceptions, message-resources, and plugins are registered at application startup.

## Requirements

### Requirement: Registration of configuration elements
At startup, an application with a valid `struts-config.xml` SHALL register all declared elements: action mappings (with their local forwards and exceptions), forms, global forwards, global exceptions, message-resources, and plugins.

#### Scenario: Startup with the blank application configuration
- **WHEN** the application starts with a `struts-config.xml` containing the action `path="/Welcome"` with the attribute `forward="/pages/Welcome.jsp"`, the global forward `name="welcome"` with `path="/Welcome.do"`, and `<message-resources parameter="MessageResources"/>`
- **THEN** the `/Welcome` mapping, the `welcome` global forward, and the message-resources with parameter `MessageResources` are registered and available to request processing

#### Scenario: Form and plugin from the configuration
- **WHEN** `struts-config.xml` declares a `<form-bean>` and a `<plug-in className="...">`
- **THEN** the form is registered by name, and the plugin is included in the configuration's plugin list

### Requirement: Merging the list of configuration files
The value of the `config` init-param SHALL be interpreted as a list of configuration file paths (comma-separated) for the default module; all files in the list SHALL be read and merged into the default module's configuration. Each init-param of the form `config/<prefix>` (for example `config/exercise`) SHALL specify the list of files for a separate module with the prefix `/<prefix>` (for example `/exercise`).

#### Scenario: Multiple files in config
- **WHEN** the init-param `config` equals `/WEB-INF/struts-config.xml,/WEB-INF/struts-config-extra.xml` and both files exist
- **THEN** elements of both files are registered in the default module's configuration

#### Scenario: Module via the config/exercise init-param
- **WHEN** web.xml declares the init-param `config/exercise` with the value `/WEB-INF/exercise/struts-config.xml`
- **THEN** the file is parsed into the configuration of the module with prefix `/exercise`, and its elements are registered there independently of the default module

### Requirement: Startup error on invalid configuration
If a file from the `config` init-param is missing or cannot be parsed, application startup SHALL fail with an error containing that file's name.

#### Scenario: Missing file
- **WHEN** the init-param `config` points to a file that does not exist in the application
- **THEN** startup fails, and the error message names the path of the missing file

#### Scenario: Invalid XML
- **WHEN** a configuration file contains syntactically invalid XML or does not conform to the DTD
- **THEN** startup fails with the file name in the error message

### Requirement: Registration of configuration modules
All declared modules SHALL be parsed at startup and registered under their prefixes; an unregistered prefix in a request falls back to the default module. A module file parsing error SHALL lead to a startup error naming the file.

#### Scenario: Multiple modules
- **WHEN** web.xml declares `config/exercise` and `config/dispatch` with existing files
- **THEN** the modules `/exercise` and `/dispatch` are registered alongside the default module

#### Scenario: Broken module file
- **WHEN** the init-param `config/dispatch` points to a missing file
- **THEN** startup fails with an error naming that file

### Requirement: Startup validation of the request processor class

At startup, each module's `processorClass` SHALL be validated. An empty value, the classic default class, and the Tiles processor class SHALL select the built-in lifecycle. Any other value SHALL name a class that loads and extends the engine's public request processor base type; otherwise startup SHALL fail with an error naming the property, the value, the module prefix, and the required base type.

#### Scenario: Custom processor subclass starts

- **WHEN** a module declares a `processorClass` whose class extends the engine's request processor base type
- **THEN** the module starts and the class is used as that module's request processor

#### Scenario: Unloadable processor class fails startup

- **WHEN** a module declares a `processorClass` that cannot be loaded
- **THEN** startup fails with an error naming `processorClass`, the value, the module prefix, and the required base type

#### Scenario: Incompatible processor class fails startup

- **WHEN** a module declares a `processorClass` that loads but does not extend the engine's request processor base type
- **THEN** startup fails with an error naming `processorClass`, the value, the module prefix, and the required base type

#### Scenario: Built-in processor classes start

- **WHEN** a module declares the classic default processor class or the Tiles processor class
- **THEN** the module starts without errors and uses the built-in lifecycle

#### Scenario: Empty and absent processor class start

- **WHEN** a module declares `<controller/>` without `processorClass`, or declares `processorClass=""`
- **THEN** the built-in lifecycle applies and the module starts without errors

### Requirement: Startup failure on commons-chain controller settings
A controller configuration whose `catalog` or `command` attribute differs from the classic default value SHALL fail application startup with an error naming the property, the offending value, and the module prefix, because commons-chain configuration has no meaning on the engine and the chain logic it selects would be silently skipped.

#### Scenario: Custom chain command fails startup
- **WHEN** a module's `struts-config.xml` declares `<controller command="custom-chain"/>`
- **THEN** startup fails with an error naming `command`, the value `custom-chain`, and the module prefix

#### Scenario: Default chain values start
- **WHEN** a module declares `<controller catalog="struts" command="servlet-standard"/>`
- **THEN** the module starts without errors

### Requirement: Startup warning for the controller buffer size
A controller configuration with a `bufferSize` other than the classic default SHALL NOT fail startup; the engine SHALL log a startup warning naming the property, the offending value, and the module prefix, because the buffer size is a tuning knob with no implemented effect rather than a behavior difference.

#### Scenario: Non-default buffer size warns and starts
- **WHEN** a module declares `<controller bufferSize="8192"/>`
- **THEN** the application starts and a warning naming `bufferSize`, the value `8192`, and the module prefix is logged

#### Scenario: Default buffer size starts silently
- **WHEN** a module declares `<controller bufferSize="4096"/>` or omits the attribute
- **THEN** the module starts without a buffer-size warning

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
