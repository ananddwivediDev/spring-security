package com.interview.spring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TOPIC: integration testing with the FULL application context + MockMvc (no real server started).
 * Covers 401 vs 403, HTTP Basic, JWT login, URL rules, method security, validation and CRUD.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityAndApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private static final String VALID_EMPLOYEE = """
            {"code":"%s","name":"Test Person","email":"%s","salary":50000,
             "joiningDate":"2024-01-15","departmentName":"Engineering"}""";

    @Test
    @DisplayName("Public endpoint works without login")
    void publicEndpoint() throws Exception {
        mvc.perform(get("/api/core/greet").param("lang", "hi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Namaste, Developer!"))
                .andExpect(jsonPath("$.chosenBean").value("HindiGreetingService"));
    }

    @Test
    @DisplayName("401 Unauthorized: protected endpoint without credentials")
    void noCredentials() throws Exception {
        mvc.perform(get("/api/v1/employees")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("HTTP Basic: correct password -> 200, wrong password -> 401")
    void basicAuth() throws Exception {
        mvc.perform(get("/api/v1/employees").with(httpBasic("user", "user123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.size").value(5));
        mvc.perform(get("/api/v1/employees").with(httpBasic("user", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("JWT: login returns a token that works as a Bearer token")
    void jwtLogin() throws Exception {
        String token = login("admin", "admin123");
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.authorities", hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.authenticationType").value("JwtAuthenticationToken"));
    }

    @Test
    @DisplayName("JWT: wrong password on login -> 401, tampered token -> 401")
    void jwtFailures() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized());
        String token = login("user", "user123");
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token + "tampered"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Register a new user, then log in with it")
    void registerThenLogin() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newbie\",\"password\":\"secret99\"}"))
                .andExpect(status().isCreated());
        String token = login("newbie", "secret99");
        mvc.perform(get("/api/v1/employees").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("403 Forbidden: USER on ADMIN URLs; ADMIN allowed")
    void roleBasedUrls() throws Exception {
        mvc.perform(get("/api/admin/stats").with(httpBasic("user", "user123"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/stats").with(httpBasic("admin", "admin123"))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/employees").with(httpBasic("user", "user123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EMPLOYEE.formatted("EMP-950", "x950@corp.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Validation: invalid body -> 400 with field errors")
    void validation() throws Exception {
        mvc.perform(post("/api/v1/employees").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X1\",\"name\":\"\",\"email\":\"not-an-email\",\"salary\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.code").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.salary").exists());
    }

    @Test
    @DisplayName("CRUD: ADMIN creates (201 + Location), USER cannot delete (403), ADMIN deletes (204)")
    void createAndDelete() throws Exception {
        MvcResult created = mvc.perform(post("/api/v1/employees").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EMPLOYEE.formatted("EMP-901", "test901@corp.com")))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.departmentName").value("Engineering"))
                .andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(delete("/api/v1/employees/{id}", id).with(httpBasic("user", "user123")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/employees/{id}", id).with(httpBasic("admin", "admin123")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/employees/{id}", id).with(httpBasic("admin", "admin123")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Duplicate email -> 409 Conflict")
    void duplicate() throws Exception {
        mvc.perform(post("/api/v1/employees").with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EMPLOYEE.formatted("EMP-902", "asha@corp.com")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Method security: @PostAuthorize and SpEL on method arguments")
    void methodSecurity() throws Exception {
        mvc.perform(get("/api/method-security/notes/user").with(httpBasic("user", "user123")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/method-security/notes/admin").with(httpBasic("user", "user123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/method-security/profile/user").with(httpBasic("user", "user123")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/method-security/profile/admin").with(httpBasic("user", "user123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/method-security/secured-admin").with(httpBasic("user", "user123")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/method-security/jsr250-admin").with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Actuator: health is public, other endpoints need ADMIN")
    void actuator() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.employeeData.status").value("UP"));
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").with(httpBasic("admin", "admin123"))).andExpect(status().isOk());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        JsonNode json = mapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
