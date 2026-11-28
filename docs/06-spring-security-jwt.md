# 06 · Spring Security: Authentication, Authorization, JWT, Method Security, CSRF, CORS, OAuth2

**Code:** [`security/`](../src/main/java/com/interview/spring/security): [`SecurityConfig`](../src/main/java/com/interview/spring/security/SecurityConfig.java), [`DbUserDetailsService`](../src/main/java/com/interview/spring/security/DbUserDetailsService.java), [`TokenService`](../src/main/java/com/interview/spring/security/TokenService.java), [`AuthController`](../src/main/java/com/interview/spring/security/AuthController.java), [`MethodSecurityController`](../src/main/java/com/interview/spring/security/MethodSecurityController.java) · Tests: [`SecurityAndApiIntegrationTest`](../src/test/java/com/interview/spring/SecurityAndApiIntegrationTest.java)

**Users:** `admin / admin123` (ADMIN, USER) · `user / user123` (USER)

---

## Hands-on lab (do these in order)

| # | Request | Expected | Concept |
|---|---|---|---|
| 1 | `GET /api/v1/employees` (no auth) | **401** | not authenticated |
| 2 | same with Basic `user:user123` | 200 | HTTP Basic + DB users + BCrypt |
| 3 | `POST /api/auth/login` `{"username":"admin","password":"admin123"}` | 200 + `accessToken` | issuing a JWT |
| 4 | paste the token into [jwt.io](https://jwt.io) | see `sub`, `roles`, `exp`, `iss` | JWT structure |
| 5 | `GET /api/auth/me` with `Authorization: Bearer <token>` | 200, `JwtAuthenticationToken` | stateless auth |
| 6 | `GET /api/admin/stats` as `user` | **403** | URL authorisation |
| 7 | `DELETE /api/v1/employees/1` as `user` | **403** | `@PreAuthorize` |
| 8 | `GET /api/method-security/notes/admin` as `user` | **403** | `@PostAuthorize` |
| 9 | `GET /api/method-security/profile/user` as `user` | 200 | SpEL with arguments |
| 10 | change 1 character of the token, call `/api/auth/me` | **401** | signature verification |
| 11 | `POST /api/auth/register` then log in | 201, then 200 | registration with hashed password |

In Swagger UI (`/swagger-ui.html`) click **Authorize** and paste the token (bearerAuth) or use basicAuth.

---

### Q1. Authentication vs authorisation?
**Authentication**: *who are you?* (password, token, certificate). Failure → **401 Unauthorized**.
**Authorisation**: *what are you allowed to do?* (roles/permissions). Failure → **403 Forbidden**.

### Q2. Explain the Spring Security architecture / filter chain.
`DelegatingFilterProxy` (a servlet filter registered by Boot) → `FilterChainProxy` (`springSecurityFilterChain`) → picks the first matching **`SecurityFilterChain`** → ordered filters, e.g.:
`DisableEncodeUrlFilter → SecurityContextHolderFilter → HeaderWriterFilter → CorsFilter → LogoutFilter → BearerTokenAuthenticationFilter → BasicAuthenticationFilter → RequestCacheAwareFilter → AnonymousAuthenticationFilter → ExceptionTranslationFilter → AuthorizationFilter`
Enable `logging.level.org.springframework.security=TRACE` to see each filter per request.

### Q3. What are the core components?
* `SecurityContextHolder` → `SecurityContext` → `Authentication` (principal, credentials, authorities). It's ThreadLocal by default.
* `AuthenticationManager` (usually `ProviderManager`) → delegates to `AuthenticationProvider`s (`DaoAuthenticationProvider`, `JwtAuthenticationProvider`...)
* `UserDetailsService` → loads `UserDetails` (username, password hash, authorities, enabled/locked flags)
* `PasswordEncoder` → `matches(raw, hash)`
* `AuthorizationManager` → decides access (URL rules and method rules)
* `ExceptionTranslationFilter` → `AuthenticationEntryPoint` (401) / `AccessDeniedHandler` (403)

### Q4. Walk through what happens on a Basic-auth login.
`BasicAuthenticationFilter` decodes the header → `UsernamePasswordAuthenticationToken` (unauthenticated) → `ProviderManager` → `DaoAuthenticationProvider` → `DbUserDetailsService.loadUserByUsername` → `PasswordEncoder.matches` → authenticated token with authorities → stored in the `SecurityContext` → request continues → `AuthorizationFilter` checks the rules.

### Q5. How do you configure security in Spring Security 6 / Boot 3?
Declare a `SecurityFilterChain` `@Bean` with the **lambda DSL**. `WebSecurityConfigurerAdapter` was removed. Rules are evaluated **top to bottom and the first match wins**, so put specific rules first and `anyRequest()` last. `authorizeRequests`/`antMatchers` are replaced by `authorizeHttpRequests`/`requestMatchers`.

### Q6. `hasRole` vs `hasAuthority`?
A role is an authority with the `ROLE_` prefix. `hasRole('ADMIN')` checks `ROLE_ADMIN`; `hasAuthority('employee:write')` checks the exact string. Use roles for coarse groups and authorities for fine-grained permissions.

### Q7. How should passwords be stored?
Never in plain text, and never with fast hashes (MD5/SHA). Use an adaptive, salted hash: **BCrypt** (default), SCrypt, Argon2 or PBKDF2. `DelegatingPasswordEncoder` stores `{bcrypt}$2a$10$...` so the algorithm can be upgraded later. BCrypt is deliberately slow (cost factor 10 = 2^10 rounds).

### Q8. Session-based vs token-based (JWT) authentication?
| Session (stateful) | JWT (stateless) |
|---|---|
| server stores the session; client holds a `JSESSIONID` cookie | the server stores nothing; the token carries the claims |
| easy revocation (invalidate session) | hard to revoke before expiry (short expiry + refresh tokens, or a deny-list) |
| needs sticky sessions or a shared store (Redis) when scaled | scales horizontally; good for APIs and microservices |
| needs CSRF protection | not vulnerable to CSRF if sent in the `Authorization` header |
This project: `SessionCreationPolicy.STATELESS`, so no `HttpSession` is ever created.

### Q9. What is a JWT? Structure? Is it encrypted?
`header.payload.signature`, each part Base64URL-encoded.
Header `{"alg":"HS256"}`; payload (claims) `{"iss":"spring-interview-lab","sub":"admin","roles":["ADMIN","USER"],"iat":..,"exp":..}`; signature = HMAC-SHA256(header + "." + payload, secret).
It is **signed, not encrypted**: anyone can read the payload, so never put secrets in it. JWE is the encrypted variant.

### Q10. HS256 vs RS256?
HS256 uses one **shared secret** to sign and verify (simple; used here, all in one service). RS256/ES256 sign with a **private key** and verify with the **public key** (JWKS endpoint). Use RS256 when many services verify tokens issued by one authorisation server (Keycloak, Okta, Auth0, Spring Authorization Server).

### Q11. How is the JWT validated in this project?
`oauth2ResourceServer(jwt)` adds `BearerTokenAuthenticationFilter` → `JwtDecoder` (`NimbusJwtDecoder` with the HMAC key) verifies the **signature**, `exp`/`nbf` and the **issuer** → `JwtAuthenticationConverter` maps the `roles` claim to `ROLE_*` authorities → `JwtAuthenticationToken`. No database access per request.

### Q12. Access token vs refresh token?
The access token is short-lived (minutes) and sent with every request. The refresh token is long-lived, stored securely, and used only to get a new access token, which gives revocation points and limits damage if an access token leaks.

### Q13. Where should a browser store the JWT?
An `HttpOnly; Secure; SameSite` **cookie** (immune to XSS reading, but then you need CSRF protection), or in memory. `localStorage` is readable by any XSS script.

### Q14. What is CSRF? Why is it disabled here?
Cross-Site Request Forgery: a malicious site makes the victim's browser send a request **with its cookies** to your app. Spring Security protects against it with a synchronizer token. A **stateless API using `Authorization` headers** isn't vulnerable, because browsers don't attach that header automatically, so CSRF is disabled. Keep it **enabled** for session/cookie-based web apps.

### Q15. What is CORS, and how does it relate to security?
The browser's same-origin policy blocks cross-origin requests unless the server allows them. Configure `CorsConfigurationSource` + `http.cors()` so the `CorsFilter` runs **before** authentication; otherwise OPTIONS preflights get 401. CORS is not a server-side security feature: it only relaxes a browser restriction.

### Q16. Method-level security annotations?
Enable with `@EnableMethodSecurity` (replaces `@EnableGlobalMethodSecurity`).
* `@PreAuthorize("hasRole('ADMIN')")`: checked before the call; supports SpEL with arguments: `#username == authentication.name`
* `@PostAuthorize("returnObject.owner() == authentication.name")`: checked after the call, on the return value
* `@PreFilter` / `@PostFilter`: filter collections
* `@Secured("ROLE_ADMIN")` (`securedEnabled = true`) and `@RolesAllowed("ADMIN")` (JSR-250, `jsr250Enabled = true`): no SpEL
Like `@Transactional`, these are **proxy-based** (self-invocation is not secured).

### Q17. URL security vs method security: which should you use?
Both (defence in depth). URL rules are coarse, fast and in one place (`/api/admin/**`). Method rules sit next to the business logic and can use arguments and return values. Here, GET/POST/PUT `/api/v1/**` use URL rules and DELETE uses `@PreAuthorize`.

### Q18. How do you get the current user?
Add an `Authentication` parameter (see `/api/auth/me`), use `@AuthenticationPrincipal UserDetails user` / `@AuthenticationPrincipal Jwt jwt`, or call `SecurityContextHolder.getContext().getAuthentication()` (used in `JpaAuditingConfig` for `@CreatedBy`).

### Q19. Does the SecurityContext propagate to `@Async` threads?
Not by default (ThreadLocal). Use `DelegatingSecurityContextAsyncTaskExecutor` or `SecurityContextHolder.setStrategyName(MODE_INHERITABLETHREADLOCAL)`.

### Q20. How do you customise 401/403 responses?
`http.exceptionHandling(e -> e.authenticationEntryPoint(...).accessDeniedHandler(...))`, or for JWT `oauth2ResourceServer(o -> o.authenticationEntryPoint(...))`.

### Q21. OAuth2 vs OpenID Connect vs JWT?
* **OAuth2**: an *authorisation* framework (delegated access: "this app can read my calendar"). Roles: resource owner, client, authorisation server, resource server. Grants: Authorization Code (+PKCE), Client Credentials (service-to-service), Refresh Token. (Implicit and Password are deprecated.)
* **OpenID Connect**: an *authentication* layer on top of OAuth2 (adds the `id_token` and a user-info endpoint). "Login with Google."
* **JWT**: a *token format* often used for OAuth2 access tokens and OIDC ID tokens.
In Spring: `spring-boot-starter-oauth2-client` (login with Google/Keycloak), `-oauth2-resource-server` (validate tokens; used here), Spring Authorization Server (issue tokens).

### Q22. How do you secure service-to-service calls in microservices?
OAuth2 **Client Credentials** grant with tokens from a central auth server, validated by each resource server via JWKS. Alternatives: mTLS, an API gateway validating tokens and relaying them (`TokenRelay`).

### Q23. Common attacks and Spring Security's defaults?
CSRF tokens, session fixation protection (new session ID on login), security headers (`X-Content-Type-Options`, `X-Frame-Options: DENY`, which is relaxed to `SAMEORIGIN` here for the H2 console, HSTS, Cache-Control), password hashing, and timing-safe comparisons.

### Q24. How do you test secured endpoints?
`spring-security-test`: `@WithMockUser(roles = "ADMIN")`, `.with(httpBasic("user", "pw"))`, `.with(jwt().authorities(...))`, `.with(csrf())`. See `SecurityAndApiIntegrationTest`.

### Q25. How do you implement logout with JWT?
The client deletes the token. On the server, keep tokens short-lived and maintain a deny-list (e.g. Redis keyed by `jti`) until expiry, or rotate refresh tokens.
