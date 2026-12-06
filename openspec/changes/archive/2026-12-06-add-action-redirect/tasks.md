# Tasks

## 1. ActionRedirect class

- [x] 1.1 Add `org.apache.struts.action.ActionRedirect` with the reference constructors (default, path, name/path/module, `ForwardConfig` copy), `addParameter`, `setAnchor`, `getOriginalPath`, `getParameterString`, `getAnchorString`, `getPath` and `toString`; verify the class compiles with `./mvnw -pl spring-struts1-core -DskipTests compile`
- [x] 1.2 Add unit tests covering the redirect flag, encoded single and repeated parameters, an existing query string, an anchor, a null anchor and copying from `ForwardConfig` (including arbitrary properties); verify with `./mvnw -pl spring-struts1-core -Dtest=ActionRedirectTest test`

## 2. Request parameter copying

- [x] 2.1 Add `RequestUtils.populate(ActionRedirect, HttpServletRequest)` that copies all single- and multi-valued request parameters; verify with a `MockHttpServletRequest`-based unit test in the same test class
- [x] 2.2 Add an integration test where an action returns `ActionRedirect` with a runtime parameter and the response is a 302 whose `Location` contains the encoded parameter; verify with `./mvnw -pl spring-struts1-core -Dtest=EngineRequestProcessingTest test`

## 3. Verification

- [x] 3.1 Run `./mvnw -pl spring-struts1-core verify` and confirm tests, Checkstyle and SpotBugs pass

## Workflow follow-up

- Archive the change after review and spec sync.
