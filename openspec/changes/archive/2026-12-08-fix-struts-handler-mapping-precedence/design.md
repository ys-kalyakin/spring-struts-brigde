# Design

## Context

See `proposal.md` — Why for the problem. The relevant mechanics:

- `StrutsHandlerMapping` extends Spring MVC's `AbstractHandlerMapping`. Its inherited default order is `Ordered.LOWEST_PRECEDENCE` (`Integer.MAX_VALUE`).
- Spring MVC's `WebMvcConfigurationSupport` registers the resource handler at `Integer.MAX_VALUE - 1` and the default-servlet handler at `Integer.MAX_VALUE`; Spring Boot's MVC auto-configuration adds a `/**` resource handler through the same mechanism. When several handler mappings accept a request, the `DispatcherServlet` consults them in order and the first non-null handler wins.
- The starter's `StrutsBootConfigurer` sets `Ordered.HIGHEST_PRECEDENCE` on `StrutsHandlerMapping`, which is why starter-based applications route correctly. Manual `@Import(StrutsEngineConfiguration.class)` does not, so a `/**` resource handler consumes `*.do` requests and returns 404.
- `StrutsEngineConfiguration` is plain Spring Framework configuration; core has no Spring Boot dependency and must keep working in classic WAR mode and in Boot.

## Goals / Non-Goals

**Goals:**

- Manual engine configuration routes requests matching the Struts servlet mapping to the engine when the same `DispatcherServlet` also serves REST controllers and static resources.
- The fix lives in the shared engine code and covers every construction path of the handler mapping.
- Non-Struts paths continue to be handled by other Spring MVC mappings.

**Non-Goals:**

- Registering or mapping a `DispatcherServlet` from core; that remains the application's or the starter's responsibility.
- Synchronizing `spring.struts1.mapping.url-pattern` in manual mode; the starter owns that property.
- Making a bare `@Import(StrutsEngineConfiguration.class)` in a Spring Boot root context equivalent to the starter: Boot root contexts do not provide a `ServletConfig`, and that bootstrap concern is separate from handler-mapping order.
- Changing the default `*.do` servlet mapping or other request-processing semantics.

## Decisions

### 1. Set highest precedence as the default in `StrutsHandlerMapping`

In the `StrutsHandlerMapping` constructor, call `setOrder(Ordered.HIGHEST_PRECEDENCE)`. This makes the class own the invariant that it must be consulted before catch-all resource and default-servlet mappings. Alternative: set the order in the `strutsHandlerMapping` bean method of `StrutsEngineConfiguration` — rejected because a user `@Bean` override (the existing `SuffixITConfig` pattern) or direct construction would not get the fix, and the bug would recur.

`AbstractHandlerMapping.setOrder` remains public, so an application that deliberately wants a different precedence can override it after construction. The starter's `StrutsBootConfigurer` keeps setting the same value; the assignment becomes redundant but harmless and avoids touching the starter in this fix.

### 2. Routing behavior is unchanged for paths the engine does not recognize

`StrutsHandlerMapping.getHandlerInternal` already returns `null` when the path does not match the servlet mapping or no action mapping exists. With the higher order, such requests fall through to the remaining handler mappings, so REST controllers, static resources, and unknown-path 404 behavior stay as before. A static file literally named `x.do` is still served when no action mapping `/x` exists.

### 3. Verification through a real shared servlet container

Add a unit assertion that a new `StrutsHandlerMapping` exposes `Ordered.HIGHEST_PRECEDENCE`. Add a request-level integration test on `TomcatTestServer` with a web application whose `DispatcherServlet` is mapped to `/` and whose context:

- imports `StrutsEngineConfiguration`,
- has `@EnableWebMvc` and a REST controller,
- registers a `/**` resource handler (the mapping that reproduced the 404),
- provides the classic `config` init-param.

Assertions: `/Welcome.do` reaches the action, `/api/...` reaches the REST controller, and an unregistered `*.do` path returns 404. The coexistence test fails before the order change and passes after it.

## Risks / Trade-offs

- [Struts mapping now runs before all other handler mappings] → It returns `null` for paths outside its servlet mapping, so unrelated routing is unaffected; applications that intentionally map a controller to a path that is also a registered Struts action can still lower the order explicitly.
- [Manual Boot import still lacks a `ServletConfig`] → Use the starter for Boot root-context wiring; this change fixes routing, not bootstrap. The limitation is documented in the design and is outside this change.
- [The starter now sets a redundant order] → No behavior change; leaving it avoids an unrelated starter edit and keeps the starter safe if the core default changes later.
