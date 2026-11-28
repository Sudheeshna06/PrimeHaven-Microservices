package com.primehaven.visit.integration;

import com.jayway.jsonpath.JsonPath;
import com.primehaven.visit.repository.VisitRepository;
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
import java.time.LocalDate;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Visit Service Integration, Date Validation & Status Workflow Tests")
class VisitControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VisitRepository visitRepository;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDb() {
        visitRepository.deleteAll();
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
    @DisplayName("rejects past visit dates (400), enforces RBAC on CONFIRMED vs CANCELLED (403/200)")
    void visitSchedulingAndStatusWorkflow() throws Exception {
        String userToken = mintToken("visitor1", "ROLE_USER");
        String adminToken = mintToken("admin", "ROLE_ADMIN");
        String futureDate = LocalDate.now().plusDays(3).toString();
        String pastDate = LocalDate.now().minusDays(2).toString();

        // Past date rejected by @FutureOrPresent
        mockMvc.perform(post("/visits")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "propertyId": 1, "userId": 5, "visitDate": "%s", "notes": "Morning" }
                                """.formatted(pastDate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.visitDate").exists());

        // Schedule valid visit -> REQUESTED
        MvcResult created = mockMvc.perform(post("/visits")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "propertyId": 1, "userId": 5, "visitDate": "%s", "notes": "10:30 AM" }
                                """.formatted(futureDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andReturn();

        Number idNum = JsonPath.read(created.getResponse().getContentAsString(), "$.visitId");
        long id = idNum.longValue();

        // Normal user cannot CONFIRM -> 403 Forbidden
        mockMvc.perform(patch("/visits/{id}/status", id)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CONFIRMED" }
                                """))
                .andExpect(status().isForbidden());

        // Admin can CONFIRM -> 200 OK
        mockMvc.perform(patch("/visits/{id}/status", id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CONFIRMED", "notes": "Confirmed by agent" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Normal user can CANCEL own visit -> 200 OK
        mockMvc.perform(patch("/visits/{id}/status", id)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CANCELLED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
