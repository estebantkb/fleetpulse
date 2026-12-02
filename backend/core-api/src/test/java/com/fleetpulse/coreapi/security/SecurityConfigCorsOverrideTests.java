package com.fleetpulse.coreapi.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:security-cors-override-test;DB_CLOSE_DELAY=-1",
        "CORS_ALLOWED_ORIGINS=https://qa.example.com"
})
@AutoConfigureMockMvc
class SecurityConfigCorsOverrideTests {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private StringRedisTemplate redis;

    @Test
    void allowsPreflightFromOverriddenCorsAllowedOrigins() throws Exception {
        mvc.perform(options("/api/v1/vehicles")
                        .header("Origin", "https://qa.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://qa.example.com"));
    }
}
