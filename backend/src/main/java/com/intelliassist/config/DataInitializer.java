package com.intelliassist.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.entity.Role;
import com.intelliassist.entity.User;
import com.intelliassist.repository.UserRepository;

/**
 * Creates the first ADMIN account on startup from ADMIN_EMAIL / ADMIN_PASSWORD (env or .env).
 * Nothing is hardcoded, and nothing happens if the admin already exists.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           AdminProperties adminProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminProperties = adminProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = adminProperties.email();
        String password = adminProperties.password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("ADMIN_EMAIL / ADMIN_PASSWORD not set: no admin account was created");
            return;
        }
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must be at least 8 characters: no admin account was created");
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        String name = adminProperties.fullName() == null || adminProperties.fullName().isBlank()
                ? "Platform Admin" : adminProperties.fullName();
        userRepository.save(new User(name, normalized, passwordEncoder.encode(password), Role.ADMIN));
        log.info("Admin account created for {}", normalized);
    }
}
