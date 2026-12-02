package com.fleetpulse.coreapi.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:security-config-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class SecurityConfigTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private StringRedisTemplate redis;

    @Mock
    private HashOperations<String, String, String> hashes;

    @BeforeAll
    void seedDatabase() {
        jdbc.sql("CREATE TABLE user_profile (id UUID, account_id INT, keycloak_id VARCHAR, role VARCHAR)").update();
        jdbc.sql("""
                CREATE TABLE vehicle (id UUID, account_id INT, plate VARCHAR, model VARCHAR,
                                      driver_id UUID, owner_id UUID)
                """).update();
        jdbc.sql("""
                CREATE TABLE gps_device (vehicle_id UUID, imei VARCHAR, type VARCHAR,
                                         ownership VARCHAR, installation_status VARCHAR)
                """).update();

        UUID adminId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        jdbc.sql("INSERT INTO user_profile VALUES (:id, 1, 'admin-a', 'ACCOUNT_ADMIN')")
                .param("id", adminId).update();
        jdbc.sql("INSERT INTO vehicle VALUES (:id, 1, 'A-001', 'Hilux', NULL, NULL)")
                .param("id", vehicleId).update();
        jdbc.sql("INSERT INTO gps_device VALUES (:vehicleId, '111111111111111', 'PHONE', 'FLEET', 'ACTIVE')")
                .param("vehicleId", vehicleId).update();
    }

    @Test
    void rejectsUnauthenticatedVehiclesRequestWithBearerChallenge() throws Exception {
        mvc.perform(get("/api/v1/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Bearer")));
    }

    @Test
    void allowsAuthenticatedAdminToReadVehicles() throws Exception {
        when(redis.<String, String>opsForHash()).thenReturn(hashes);
        when(hashes.entries(anyString())).thenReturn(Map.of());

        mvc.perform(get("/api/v1/vehicles")
                        .with(jwt().jwt(token -> token.subject("admin-a"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].plate").value("A-001"));
    }

    @Test
    void rejectsUnmappedPathWithoutTokenAsUnauthorizedNotNotFound() throws Exception {
        mvc.perform(get("/api/anything"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void permitsActuatorHealthWithoutToken() throws Exception {
        MvcResult result = mvc.perform(get("/actuator/health")).andReturn();
        assertThat(result.getResponse().getStatus()).isNotIn(401, 403);
    }

    @Test
    void combinesRealmRolesWithScopeAuthoritiesAndKeepsSubjectPrincipal() {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .claim("scope", "openid profile")
                .claim("realm_access", Map.of("roles", List.of("ACCOUNT_ADMIN", "DRIVER")))
                .build();

        var auth = jwtAuthenticationConverter.convert(token);
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("admin-a");
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_ACCOUNT_ADMIN", "ROLE_DRIVER", "SCOPE_openid", "SCOPE_profile");
    }

    @Test
    void allowsPreflightFromConfiguredLocalOrigin() throws Exception {
        mvc.perform(options("/api/v1/vehicles")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void rejectsPreflightFromDisallowedOrigin() throws Exception {
        mvc.perform(options("/api/v1/vehicles")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
