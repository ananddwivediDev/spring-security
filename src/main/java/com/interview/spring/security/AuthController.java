package com.interview.spring.security;

import com.interview.spring.data.entity.AppUser;
import com.interview.spring.data.repository.AppUserRepository;
import com.interview.spring.security.AuthDtos.LoginRequest;
import com.interview.spring.security.AuthDtos.RegisterRequest;
import com.interview.spring.security.AuthDtos.TokenResponse;
import com.interview.spring.web.exception.DuplicateResourceException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TOPIC: authentication API - login with username/password, receive a JWT, use it as Bearer token.
 *
 * <pre>
 * 1. POST /api/auth/login  {"username":"admin","password":"admin123"}   -> {"accessToken":"eyJ..."}
 * 2. GET  /api/auth/me     Authorization: Bearer eyJ...                  -> who am I + roles
 * </pre>
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "02 Security - login, register, JWT")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokenService,
                          AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Operation(summary = "Login and get a JWT (public). Try admin/admin123 or user/user123")
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        // throws BadCredentialsException (-> 401 via GlobalExceptionHandler) when the password is wrong
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        return tokenService.issue(authentication);
    }

    @Operation(summary = "Register a new user with role USER (public)")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username already taken: " + request.username());
        }
        users.save(new AppUser(request.username(), passwordEncoder.encode(request.password()), "USER"));
        return Map.of("message", "User registered. Now POST /api/auth/login", "username", request.username());
    }

    @Operation(summary = "Who am I? Works with Basic auth or a Bearer token")
    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", authentication.getName());
        result.put("authorities", authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        result.put("authenticationType", authentication.getClass().getSimpleName());
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            result.put("tokenClaims", jwtAuth.getToken().getClaims());
        }
        return result;
    }
}
