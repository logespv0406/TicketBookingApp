package com.ticketbook.auth.config;

import com.ticketbook.auth.entity.Role;
import com.ticketbook.auth.entity.User;
import com.ticketbook.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("dev")
public class DevDataSeeder {
    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (!users.existsByEmail("admin@ticketbook.com")) {
                users.save(new User("Admin", "admin@ticketbook.com",
                        encoder.encode("Admin@12345"), Role.SUPER_ADMIN));
            }
        };
    }
}
