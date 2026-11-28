# 03 · REST APIs, Validation, Exception Handling, Filters & Interceptors

**Code:** [`EmployeeController`](../src/main/java/com/interview/spring/web/EmployeeController.java), [`EmployeeDtos`](../src/main/java/com/interview/spring/web/dto/EmployeeDtos.java), [`GlobalExceptionHandler`](../src/main/java/com/interview/spring/web/exception/GlobalExceptionHandler.java), [`ValidEmployeeCode`](../src/main/java/com/interview/spring/web/validation/ValidEmployeeCode.java), [`RequestIdFilter`](../src/main/java/com/interview/spring/web/RequestIdFilter.java), [`RequestTimingInterceptor`](../src/main/java/com/interview/spring/web/RequestTimingInterceptor.java)
**Try it:** `/api/v1/employees` (login: `user/user123` to read, `admin/admin123` to write)

---

### Q1. How does a request reach your controller? (DispatcherServlet flow)
Tomcat → **Filters** (including the Spring Security filter chain) → **DispatcherServlet** → `HandlerMapping` finds the controller method → **HandlerInterceptor.preHandle** → `HandlerAdapter` resolves arguments (`@PathVariable`, `@RequestBody` via `HttpMessageConverter`/Jackson, `@Valid`) → controller → return value written as JSON by a message converter → `postHandle` → `afterCompletion`. Exceptions go to `HandlerExceptionResolver`s (including `@ControllerAdvice`).

### Q2. `@Controller` vs `@RestController`?
`@RestController` = `@Controller` + `@ResponseBody` on every method: return values are serialised to the response body (JSON) instead of being resolved as view names.

### Q3. `@RequestParam` vs `@PathVariable` vs `@RequestBody` vs `@RequestHeader`?
* `/employees/{id}` → `@PathVariable("id")`, which identifies a resource
* `/employees?page=0&sort=salary,desc` → `@RequestParam`, for filtering, sorting and paging
* JSON payload → `@RequestBody`
* `@RequestHeader("X-Request-Id")`, `@CookieValue`, `@ModelAttribute` (form data)

### Q4. Design principles of a good REST API?
Nouns in URLs (`/employees`, not `/getEmployees`), HTTP verbs for actions, correct status codes, plural resources, nesting for relations (`/departments/{id}/employees`), statelessness, pagination, versioning, consistent error format, and HATEOAS (optional).

| Verb | Use | Idempotent | Safe | Typical status |
|---|---|---|---|---|
| GET | read | ✓ | ✓ | 200, 404 |
| POST | create / action | ✗ | ✗ | **201 + Location**, 400, 409 |
| PUT | replace | ✓ | ✗ | 200/204 |
| PATCH | partial update | ✗ (usually) | ✗ | 200 |
| DELETE | remove | ✓ | ✗ | **204**, 404 |

Hands-on: `POST /api/v1/employees` returns 201 with a `Location` header; `DELETE` returns 204.

### Q5. `ResponseEntity`?
It gives full control over status, headers and body: `ResponseEntity.created(uri).body(dto)`, `ResponseEntity.noContent().build()`. Alternatively, use `@ResponseStatus(HttpStatus.CREATED)` on the method.

### Q6. Why use DTOs instead of returning entities?
Entities expose internal fields (passwords, versions), cause `LazyInitializationException` or infinite recursion during JSON serialisation (bidirectional relations), and couple the API to the DB schema. DTOs (Java **records** here) define a stable contract and are easy to validate.

### Q7. How does validation work?
Add `spring-boot-starter-validation`, put constraints on the DTO (`@NotBlank`, `@Email`, `@Positive`, `@Size`, `@PastOrPresent`...), and mark the parameter `@Valid @RequestBody`. Failure throws `MethodArgumentNotValidException`, which `GlobalExceptionHandler` turns into **400 with a field→message map**.
* `@Valid` (Jakarta) vs `@Validated` (Spring): `@Validated` supports **groups**, and on a class it enables method-level validation of `@RequestParam`/`@PathVariable`.
* Cascade into nested objects with `@Valid` on the field.

Hands-on: POST `{"code":"X1","email":"bad"}` as admin to see every field error.

### Q8. How do you write a custom validator?
Create an annotation with `@Constraint(validatedBy = ...)` plus `message/groups/payload`, and a class that implements `ConstraintValidator<A, T>`. See [`@ValidEmployeeCode`](../src/main/java/com/interview/spring/web/validation/ValidEmployeeCode.java) (`EMP-123` format). Return `true` for null and let `@NotNull` handle nulls.

### Q9. Global exception handling?
Use `@RestControllerAdvice` with `@ExceptionHandler` methods. Spring 6 / Boot 3 support **RFC 9457 `ProblemDetail`** (`spring.mvc.problemdetails.enabled=true`):
```json
{"type":"https://httpstatuses.io/404","title":"Resource not found","status":404,
 "detail":"Employee not found: 99","instance":"/api/v1/employees/99","timestamp":"..."}
```
Mappings here: not found → 404, duplicate → 409, validation → 400, optimistic lock → 409, bad login → 401.
Other options: `@ResponseStatus` on an exception class, `ResponseStatusException`, or extending `ResponseEntityExceptionHandler`.

### Q10. `@ControllerAdvice` vs `@RestControllerAdvice`?
Same relationship as `@Controller` and `@RestController`: the Rest version adds `@ResponseBody`. You can scope one with `@RestControllerAdvice(basePackages = ...)`.

### Q11. Filter vs HandlerInterceptor vs AOP?
| | Filter | HandlerInterceptor | AOP aspect |
|---|---|---|---|
| Level | Servlet container | Spring MVC | any Spring bean method |
| Runs for | every request (static files, errors) | only DispatcherServlet-handled requests | method calls |
| Knows the handler method | ✗ | ✓ | ✓ (join point) |
| Can modify request/response objects | ✓ (wrap them) | limited | ✗ |
| Typical use | security, CORS, logging, correlation id, compression | auth checks, timing, locale | transactions, caching, metrics, auditing |
See `RequestIdFilter` (adds `X-Request-Id`) and `RequestTimingInterceptor` (logs the handler and duration).

### Q12. Pagination and sorting?
Add a `Pageable` parameter and call it with `?page=0&size=5&sort=salary,desc&sort=name,asc`. Set defaults with `@PageableDefault`. The repository returns `Page<T>` (content, totalElements, totalPages). This project maps it to its own `PageResponse` record for a stable JSON shape. Use `Slice<T>` when you don't need the total count (it saves a COUNT query).

### Q13. API versioning strategies?
URI `/api/v1/...` (used here, simple, cache friendly), request param `?version=1`, custom header `X-API-VERSION: 1`, or media type `Accept: application/vnd.company.v1+json`.

### Q14. How does Spring convert JSON? How do you customise it?
`MappingJackson2HttpMessageConverter` with an `ObjectMapper` that Boot auto-configures. Customise with `spring.jackson.*` properties, a `Jackson2ObjectMapperBuilderCustomizer` bean, or `@JsonProperty`, `@JsonIgnore`, `@JsonFormat`. Content negotiation uses the `Accept` header.

### Q15. How do you call other services? RestTemplate vs WebClient vs RestClient vs Feign?
* `RestTemplate`: classic synchronous client (maintenance mode)
* `WebClient`: reactive and non-blocking (spring-webflux)
* **`RestClient`** (Spring 6.1): a fluent synchronous client, the recommended choice for new blocking code. Hands-on: `GET /api/demo/client/self-call`
* `@HttpExchange` interfaces / OpenFeign: declarative clients

### Q16. CORS?
The browser blocks cross-origin XHR unless the server sends `Access-Control-Allow-*` headers (after an OPTIONS preflight). Configure it with a `CorsConfigurationSource` bean plus `http.cors()` (see `SecurityConfig`), or `@CrossOrigin` / `WebMvcConfigurer#addCorsMappings`. With Spring Security, configure CORS **in the security chain**, or preflight requests get rejected.

### Q17. Idempotency of POST, e.g. for payments?
Client sends an `Idempotency-Key` header, and the server stores the key with the result and returns the same response for repeats.

### Q18. How do you upload or download files?
Upload: `@RequestParam("file") MultipartFile file` (`spring.servlet.multipart.max-file-size`). Download: `ResponseEntity<Resource>` with a `Content-Disposition` header.
