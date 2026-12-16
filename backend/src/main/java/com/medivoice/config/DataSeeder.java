package com.medivoice.config;

import com.medivoice.entity.*;
import com.medivoice.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates FICTIONAL demo admin/staff accounts on first run. Change or remove before any real use. */
@Component
public class DataSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    public DataSeeder(UserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }

    @Override
    public void run(ApplicationArguments args) {
        seed("Demo Administrator", "admin@medivoice.test", System.getenv().getOrDefault("MEDIVOICE_ADMIN_PASSWORD", "Admin@12345"), Role.ADMIN);
        seed("Demo Staff Member", "staff@medivoice.test", System.getenv().getOrDefault("MEDIVOICE_STAFF_PASSWORD", "Staff@12345"), Role.STAFF);
    }

    private void seed(String name, String email, String password, Role role) {
        if (users.existsByEmail(email)) return;
        User u = new User();
        u.setFullName(name); u.setEmail(email); u.setPassword(encoder.encode(password)); u.setRole(role);
        users.save(u);
    }
}
