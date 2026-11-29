// auth/controller/UserController.java
package com.ticketbook.auth.controller;

import com.ticketbook.auth.dto.AuthDtos.UserResponse;
import com.ticketbook.auth.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {

    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/api/users/me")
    public UserResponse me(Authentication auth) {
        var u = users.findByEmail(auth.getName()).orElseThrow();
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name());
    }

    // Placeholder to verify role protection (matches /api/admin/** rule)
    @GetMapping("/api/admin/ping")
    public String adminPing() {
        return "pong";
    }
}
