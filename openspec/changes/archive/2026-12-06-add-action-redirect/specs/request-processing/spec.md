# Spec Delta

## ADDED Requirements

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
