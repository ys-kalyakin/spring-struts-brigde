# Spec Delta

## ADDED Requirements

### Requirement: Classic ActionServlet request processing
An `ActionServlet` initialized by a servlet container with the classic `config` init-param SHALL process action requests through the same populate, validate, execute, and forward lifecycle. It SHALL expose `doGet`, `doPost`, `process`, and `getRequestProcessor`.

#### Scenario: Classic web.xml deployment
- **WHEN** `web.xml` declares `ActionServlet` with `config=/WEB-INF/struts-config.xml` and maps it to `*.do`, and a request `GET /Welcome.do` arrives
- **THEN** the action mapping `/Welcome` is processed and its forward is rendered

#### Scenario: Request processor is accessible
- **WHEN** application code calls `getServlet().getRequestProcessor(moduleConfig)`
- **THEN** the processor serving that module is returned

#### Scenario: Module request
- **WHEN** a module `/admin` is configured and a request `/admin/report.do` arrives through the classic servlet
- **THEN** the request is processed by the `/report` mapping of the `/admin` module

### Requirement: ActionServlet module initialization hooks
`ActionServlet` SHALL expose the classic protected module initialization hooks, including `initModuleFormBeans`, `initModuleForwards`, `initModuleExceptionConfigs`, `initModuleActions`, `initModuleConfigFactory`, `initOther`, and `initServlet`, so subclasses overriding them compile and run.

#### Scenario: Subclass hook runs
- **WHEN** an application subclasses `ActionServlet` and overrides `initModuleFormBeans`
- **THEN** the override is invoked during startup

#### Scenario: Subclass initialization hook runs
- **WHEN** an application subclasses `ActionServlet` and overrides `initOther`
- **THEN** the override is invoked before modules are initialized
