package com.sms.config;

import com.sms.model.AppUser;
import com.sms.model.Role;
import com.sms.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the default admin account (admin / admin123) on first start. */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public DataInitializer(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (!users.existsByUsername("admin")) {
            users.save(new AppUser("admin", encoder.encode("admin123"), Role.ADMIN));
            log.info("Default admin created -> username: admin  password: admin123 (change it after first login)");
        }
    }
}
