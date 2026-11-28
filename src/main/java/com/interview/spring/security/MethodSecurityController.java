package com.interview.spring.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * TOPIC: method-level security (enabled by @EnableMethodSecurity in SecurityConfig).
 * All endpoints need a logged-in user (URL rule anyRequest().authenticated()); the annotations add finer rules.
 */
@RestController
@RequestMapping("/api/method-security")
@Tag(name = "02 Security - method level (@PreAuthorize, @PostAuthorize, @Secured, @RolesAllowed)")
public class MethodSecurityController {

    public record Note(String owner, String text) {
    }

    @Operation(summary = "@PreAuthorize(\"hasRole('USER')\") - user and admin")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/user")
    public Map<String, String> userOnly() {
        return Map.of("access", "granted to ROLE_USER via @PreAuthorize");
    }

    @Operation(summary = "@Secured(\"ROLE_ADMIN\") - admin only")
    @Secured("ROLE_ADMIN")
    @GetMapping("/secured-admin")
    public Map<String, String> securedAdmin() {
        return Map.of("access", "granted to ROLE_ADMIN via @Secured");
    }

    @Operation(summary = "@RolesAllowed(\"ADMIN\") (JSR-250) - admin only")
    @RolesAllowed("ADMIN")
    @GetMapping("/jsr250-admin")
    public Map<String, String> jsr250Admin() {
        return Map.of("access", "granted to ADMIN via @RolesAllowed");
    }

    @Operation(summary = "SpEL with method arguments: only the same user or an admin")
    @PreAuthorize("#username == authentication.name or hasRole('ADMIN')")
    @GetMapping("/profile/{username}")
    public Map<String, String> profile(@P("username") @PathVariable("username") String username) {
        return Map.of("profileOf", username, "rule", "#username == authentication.name or hasRole('ADMIN')");
    }

    @Operation(summary = "@PostAuthorize checks the RETURNED object: /notes/user works only for 'user'")
    @PostAuthorize("returnObject.owner() == authentication.name")
    @GetMapping("/notes/{owner}")
    public Note note(@PathVariable("owner") String owner) {
        return new Note(owner, "Private note of " + owner);   // the method runs, then the result is checked
    }
}
