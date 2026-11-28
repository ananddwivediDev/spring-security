package com.interview.spring.security;

import com.interview.spring.core.AppProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

/**
 * TOPIC: Spring Security configuration (Spring Security 6, lambda DSL, no WebSecurityConfigurerAdapter).
 *
 * <p>How a request flows: DelegatingFilterProxy -> FilterChainProxy -> this SecurityFilterChain
 * (CorsFilter, BasicAuthenticationFilter, BearerTokenAuthenticationFilter, ..., ExceptionTranslationFilter,
 * AuthorizationFilter) -> DispatcherServlet -> controller.
 *
 * <p>Two ways to authenticate:
 * <ol>
 *   <li>HTTP Basic: {@code Authorization: Basic base64(user:pass)} - checked against the DB on every request.</li>
 *   <li>JWT: POST /api/auth/login returns a signed token, then {@code Authorization: Bearer <token>}.
 *       The token is verified with the HMAC key - no DB lookup, no server session (stateless).</li>
 * </ol>
 */
@Configuration
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)  // @PreAuthorize, @PostAuthorize, @Secured, @RolesAllowed
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtConverter)
            throws Exception {
        http
                // CSRF protects cookie/session based browser apps. A stateless token API is not vulnerable.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())                                  // uses corsConfigurationSource()
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))   // H2 console uses frames
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // order matters: first matching rule wins
                        .requestMatchers(antMatcher("/api/auth/login"), antMatcher("/api/auth/register")).permitAll()
                        .requestMatchers(antMatcher("/api/core/**"), antMatcher("/api/demo/**")).permitAll()
                        .requestMatchers(antMatcher("/swagger-ui/**"), antMatcher("/swagger-ui.html"),
                                antMatcher("/v3/api-docs/**")).permitAll()
                        .requestMatchers(antMatcher("/h2-console/**")).permitAll()
                        .requestMatchers(antMatcher("/actuator/health/**"), antMatcher("/actuator/info")).permitAll()
                        .requestMatchers(antMatcher("/error")).permitAll()
                        .requestMatchers(antMatcher("/actuator/**")).hasRole("ADMIN")
                        .requestMatchers(antMatcher("/api/admin/**")).hasRole("ADMIN")
                        // URL-level rules per HTTP method: anyone logged in may read, only ADMIN may write
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/**")).hasAnyRole("USER", "ADMIN")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/**")).hasRole("ADMIN")
                        .requestMatchers(antMatcher(HttpMethod.PUT, "/api/v1/**")).hasRole("ADMIN")
                        // DELETE is protected at METHOD level with @PreAuthorize (see EmployeeController)
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)));
        return http.build();
    }

    /**
     * DelegatingPasswordEncoder stores hashes as "{bcrypt}$2a$10$..." so the algorithm can be upgraded later
     * without breaking existing passwords. BCrypt is slow by design (salted, adaptive cost factor).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Exposes the AuthenticationManager (DaoAuthenticationProvider + our UserDetailsService) for the login API. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    // ------------------------------- JWT -------------------------------

    @Bean
    public JwtEncoder jwtEncoder(AppProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(properties)));
    }

    @Bean
    public JwtDecoder jwtDecoder(AppProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(properties))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // default validators check exp/nbf; we also require our issuer
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.jwt().issuer()));
        return decoder;
    }

    /** Maps the "roles" claim ["ADMIN","USER"] to authorities ROLE_ADMIN, ROLE_USER (needed by hasRole). */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    private static SecretKey secretKey(AppProperties properties) {
        byte[] bytes = properties.jwt().secret().getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    // ------------------------------- CORS -------------------------------

    /** Allows a front-end on another origin (React :3000, Angular :4200) to call /api/**. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
