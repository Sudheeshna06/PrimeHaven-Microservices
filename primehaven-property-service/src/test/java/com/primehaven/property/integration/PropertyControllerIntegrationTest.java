package com.primehaven.property.integration;

import com.jayway.jsonpath.JsonPath;
import com.primehaven.property.repository.PropertyRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Property Service Integration & Security Contract Tests")
class PropertyControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PropertyRepository propertyRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDb() {
        propertyRepository.deleteAll();
    }

    private String mintToken(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    @DisplayName("Security RBAC: anonymous 401, ROLE_USER 403, ROLE_ADMIN 201 + public GET + 404")
    void propertyCrudAndSecurityIntegration() throws Exception {
        String propertyJson = """
                {
                  "title": "Mythili Villa",
                  "description": "3 BHK Sea-facing villa",
                  "location": "Goa Beach Road",
                  "price": 9500000.0,
                  "status": "AVAILABLE"
                }
                """;

        // 1. No token -> 401 Unauthorized
        mockMvc.perform(post("/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. ROLE_USER -> 403 Forbidden
        String userToken = mintToken("buyer1", "ROLE_USER");
        mockMvc.perform(post("/properties")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 3. ROLE_ADMIN -> 201 Created
        String adminToken = mintToken("admin", "ROLE_ADMIN");
        MvcResult created = mockMvc.perform(post("/properties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Mythili Villa"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andReturn();

        Number idNum = JsonPath.read(created.getResponse().getContentAsString(), "$.propertyId");
        long id = idNum.longValue();

        // 4. Public GET works without JWT
        mockMvc.perform(get("/properties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/properties/instance-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("PRIMEHAVEN-PROPERTY-SERVICE"));

        // 5. Validation error on negative price -> 400
        mockMvc.perform(post("/properties")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "", "location": "", "price": -100 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.title").exists())
                .andExpect(jsonPath("$.validationErrors.price").exists());

        // 6. Delete + 404 verification
        mockMvc.perform(delete("/properties/{id}", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/properties/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
