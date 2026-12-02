// src/test/java/com/ticketbook/catalog/CatalogIntegrationTest.java
package com.ticketbook.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketbook.auth.entity.Role;
import com.ticketbook.auth.entity.User;
import com.ticketbook.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CatalogIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Test
    void adminBuildsCatalog_overlapsRejected_publicCanBrowse() throws Exception {
        users.save(new User("Admin", "admin@test.com", encoder.encode("Admin@12345"), Role.ADMIN));
        String admin = login("admin@test.com", "Admin@12345");

        long cityId = postJson("/api/admin/cities", admin,
                "{\"name\":\"Chennai\",\"state\":\"Tamil Nadu\"}", 201).get("id").asLong();

        long theatreId = postJson("/api/admin/theatres", admin,
                "{\"cityId\":%d,\"name\":\"PVR Grand\",\"address\":\"Anna Nagar\"}".formatted(cityId), 201)
                .get("id").asLong();

        JsonNode screen = postJson("/api/admin/theatres/%d/screens".formatted(theatreId), admin,
                "{\"name\":\"Screen 1\",\"rows\":5,\"seatsPerRow\":10}", 201);
        long screenId = screen.get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(50, screen.get("totalSeats").asInt());

        long movieId = postJson("/api/admin/movies", admin,
                "{\"title\":\"Test Movie\",\"durationMinutes\":120,\"language\":\"Tamil\"}", 201)
                .get("id").asLong();

        // 10:00 IST, two days from now (same local date for every show below)
        Instant ten = LocalDate.now(IST).plusDays(2).atTime(10, 0).atZone(IST).toInstant();

        // 10:00 -> ends 12:15 (120 min movie + 15 min buffer)
        postJson("/api/admin/shows", admin, showJson(movieId, screenId, ten), 201);

        // 11:00 overlaps -> 409
        postJson("/api/admin/shows", admin, showJson(movieId, screenId, ten.plusSeconds(3600)), 409);

        // 12:15 is exactly back-to-back -> allowed
        postJson("/api/admin/shows", admin, showJson(movieId, screenId, ten.plusSeconds(135 * 60)), 201);

        // Past start time -> 400
        postJson("/api/admin/shows", admin, showJson(movieId, screenId, Instant.now().minusSeconds(3600)), 400);

        // Public browse: no token needed
        LocalDate date = LocalDate.now(IST).plusDays(2);
        mvc.perform(get("/api/shows")
                        .param("movieId", String.valueOf(movieId))
                        .param("city", "chennai")
                        .param("date", date.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].theatreName").value("PVR Grand"));

        mvc.perform(get("/api/cities")).andExpect(status().isOk());
    }

    @Test
    void customerCannotUseAdminEndpoints() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Cust\",\"email\":\"cust@test.com\",\"password\":\"Password123\"}"));
        String customer = login("cust@test.com", "Password123");

        postJson("/api/admin/cities", customer, "{\"name\":\"Mumbai\",\"state\":\"Maharashtra\"}", 403);
    }

    // ---- helpers ----

    private String showJson(long movieId, long screenId, Instant start) {
        return "{\"movieId\":%d,\"screenId\":%d,\"startTime\":\"%s\",\"basePrice\":250.00}"
                .formatted(movieId, screenId, start);
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("accessToken").asText();
    }

    private JsonNode postJson(String path, String token, String body, int expectedStatus) throws Exception {
        String content = mvc.perform(post(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return content.isBlank() ? null : mapper.readTree(content);
    }
}