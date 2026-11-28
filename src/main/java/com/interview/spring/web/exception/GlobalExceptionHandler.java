package com.interview.spring.web.exception;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

/**
 * TOPIC: centralised exception handling with {@code @RestControllerAdvice} + {@code @ExceptionHandler},
 * returning RFC 9457 {@link ProblemDetail} JSON:
 * <pre>
 * { "type": "...", "title": "Not Found", "status": 404, "detail": "Employee not found: 99", "instance": "/api/v1/employees/99" }
 * </pre>
 *
 * <p>Extends {@link ResponseEntityExceptionHandler}: it already converts all standard Spring MVC exceptions
 * (400 bad JSON, 405 method not allowed, 415 unsupported media type, ...) into ProblemDetail, and we override
 * only what we want to customise. Because a ResponseEntityExceptionHandler bean now exists, Spring Boot's own
 * ProblemDetailsExceptionHandler (spring.mvc.problemdetails.enabled) backs off - otherwise it would win.
 *
 * <p>Note: AccessDeniedException from @PreAuthorize is deliberately NOT handled here so that Spring Security's
 * ExceptionTranslationFilter turns it into 403.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ProblemDetail handleDuplicate(DuplicateResourceException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate resource", ex.getMessage());
    }

    /** @Valid on a @RequestBody failed: return every invalid field (overrides the inherited handler). */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.put(fe.getField(), fe.getDefaultMessage()));
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Validation failed", "One or more fields are invalid");
        pd.setProperty("errors", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).headers(headers).body(pd);
    }

    /** @Validated on a controller + constraint on @RequestParam / @PathVariable failed. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Validation failed", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadArgument(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Bad request", ex.getMessage());
    }

    /** @Version check failed: somebody else updated the row in the meantime. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "Concurrent modification",
                "The record was modified by someone else. Reload and try again.");
    }

    /** Wrong username/password on POST /api/auth/login. */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Authentication failed", ex.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setType(URI.create("https://httpstatuses.io/" + status.value()));
        pd.setProperty("timestamp", Instant.now());
        return pd;
    }
}
