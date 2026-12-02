package com.ticketbook.inventory;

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
class SeatInventoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Test
    void creatingShowGeneratesIndependentSeatMaps() throws Exception {
        users.save(new User("Admin", "admin@test.com", encoder.encode("Admin@12345"), Role.ADMIN));
        String admin = login("admin@test.com", "Admin@12345");

        long cityId = postCreated("/api/admin/cities", admin,
                "{\"name\":\"Chennai\",\"state\":\"Tamil Nadu\"}").get("id").asLong();
        long theatreId = postCreated("/api/admin/theatres", admin,
                "{\"cityId\":%d,\"name\":\"PVR Grand\",\"address\":\"Anna Nagar\"}".formatted(cityId))
                .get("id").asLong();
        // 5 rows x 10 seats = 50 seats; the last two rows (D, E) are PREMIUM
        long screenId = postCreated("/api/admin/theatres/%d/screens".formatted(theatreId), admin,
                "{\"name\":\"Screen 1\",\"rows\":5,\"seatsPerRow\":10}").get("id").asLong();
        long movieId = postCreated("/api/admin/movies", admin,
                "{\"title\":\"Test Movie\",\"durationMinutes\":120,\"language\":\"Tamil\"}")
                .get("id").asLong();

        Instant ten = LocalDate.now(IST).plusDays(2).atTime(10, 0).atZone(IST).toInstant();
        long show1 = postCreated("/api/admin/shows", admin, showJson(movieId, screenId, ten)).get("id").asLong();
        long show2 = postCreated("/api/admin/shows", admin,
                showJson(movieId, screenId, ten.plusSeconds(5 * 3600))).get("id").asLong();

        // Public (no token) seat map for show 1
        mvc.perform(get("/api/shows/{id}/seats", show1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theatreName").value("PVR Grand"))
                .andExpect(jsonPath("$.summary.total").value(50))
                .andExpect(jsonPath("$.summary.available").value(50))
                .andExpect(jsonPath("$.summary.booked").value(0))
                .andExpect(jsonPath("$.rows.length()").value(5))
                .andExpect(jsonPath("$.rows[0].row").value("A"))
                .andExpect(jsonPath("$.rows[0].seats.length()").value(10))
                .andExpect(jsonPath("$.rows[0].seats[0].number").value(1))
                .andExpect(jsonPath("$.rows[0].seats[0].type").value("REGULAR"))
                .andExpect(jsonPath("$.rows[0].seats[0].price").value(250.0))
                // premium row: 250 x 1.5 = 375
                .andExpect(jsonPath("$.rows[4].seats[0].type").value("PREMIUM"))
                .andExpect(jsonPath("$.rows[4].seats[0].price").value(375.0));

        // Show 2 has its own full set of seats
        mvc.perform(get("/api/shows/{id}/seats", show2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").value(50))
                .andExpect(jsonPath("$.summary.available").value(50));
    }

    @Test
    void unknownShowReturns404() throws Exception {
        mvc.perform(get("/api/shows/{id}/seats", 999999)).andExpect(status().isNotFound());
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

    // Named postCreated (not "post") so it doesn't hide the static post(...) request builder
    private JsonNode postCreated(String path, String token, String body) throws Exception {
        String content = mvc.perform(post(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(content);
    }
}