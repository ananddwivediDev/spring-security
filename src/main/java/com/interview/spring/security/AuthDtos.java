package com.interview.spring.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request / response bodies of the authentication API. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[a-zA-Z0-9_]+") String username,
            @NotBlank @Size(min = 6, max = 100) String password) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds, List<String> roles) {
    }
}
