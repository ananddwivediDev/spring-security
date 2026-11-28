package com.interview.spring.security;

import com.interview.spring.data.repository.AppUserRepository;
import com.interview.spring.data.repository.EmployeeRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * ADMIN-only endpoints. Protected at URL level in SecurityConfig: {@code /api/admin/** -> hasRole("ADMIN")}.
 * Call it as "user" to see 403 Forbidden, without credentials to see 401 Unauthorized.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "02 Security - admin only (URL rule)")
public class AdminController {

    private final AppUserRepository users;
    private final EmployeeRepository employees;

    public AdminController(AppUserRepository users, EmployeeRepository employees) {
        this.users = users;
        this.employees = employees;
    }

    @Operation(summary = "Statistics (ADMIN)")
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("users", users.count(), "employees", employees.count());
    }

    @Operation(summary = "List users and roles (ADMIN). Passwords are never returned")
    @GetMapping("/users")
    public List<Map<String, String>> users() {
        return users.findAll().stream()
                .map(u -> Map.of("username", u.getUsername(), "roles", u.getRoles()))
                .toList();
    }
}
