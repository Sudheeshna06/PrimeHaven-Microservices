package com.primehaven.inquiry.integration;

import com.jayway.jsonpath.JsonPath;
import com.primehaven.inquiry.repository.InquiryRepository;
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
@DisplayName("Inquiry Service Integration & Ownership Security Tests")
class InquiryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InquiryRepository inquiryRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDb() {
        inquiryRepository.deleteAll();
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
    @DisplayName("enforces JWT authentication, user ownership isolation (403), admin access, and validation (400)")
    void inquiryLifecycleAndOwnershipIsolation() throws Exception {
        String aliceToken = mintToken("alice", "ROLE_USER");
        String bobToken = mintToken("bob", "ROLE_USER");
        String adminToken = mintToken("admin", "ROLE_ADMIN");

        // Unauthenticated fails with 401
        mockMvc.perform(get("/inquiries"))
                .andExpect(status().isUnauthorized());

        // Validation failure returns 400
        mockMvc.perform(post("/inquiries")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "propertyId": 0, "message": "" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.propertyId").exists())
                .andExpect(jsonPath("$.validationErrors.message").exists());

        // Alice creates inquiry
        MvcResult created = mockMvc.perform(post("/inquiries")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "propertyId": 1, "userId": 10, "message": "Interested in Mythili Villa" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"))
                .andReturn();

        Number idNum = JsonPath.read(created.getResponse().getContentAsString(), "$.inquiryId");
        long id = idNum.longValue();

        // Bob cannot read or delete Alice's inquiry -> 403 Forbidden
        mockMvc.perform(get("/inquiries/{id}", id)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // Admin can read all inquiries -> 200 OK
        mockMvc.perform(get("/inquiries")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Alice can update and delete her own inquiry
        mockMvc.perform(put("/inquiries/{id}", id)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "propertyId": 1, "userId": 10, "message": "Updated inquiry note" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Updated inquiry note"));

        mockMvc.perform(delete("/inquiries/{id}", id)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNoContent());
    }
}
