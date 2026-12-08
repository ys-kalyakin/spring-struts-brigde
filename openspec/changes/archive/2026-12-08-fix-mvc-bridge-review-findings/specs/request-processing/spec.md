# Spec Delta

## ADDED Requirements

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
