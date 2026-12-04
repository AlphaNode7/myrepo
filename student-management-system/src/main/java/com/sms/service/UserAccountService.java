package com.sms.service;

import com.sms.model.AppUser;
import com.sms.model.Role;
import com.sms.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserAccountService {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    public UserAccountService(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public AppUser newAccount(String username, String rawPassword, Role role) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Username is required");
        if (rawPassword == null || rawPassword.length() < 4)
            throw new IllegalArgumentException("Password must be at least 4 characters");
        if (users.existsByUsername(username.trim()))
            throw new IllegalArgumentException("Username '" + username + "' is already taken");
        return new AppUser(username.trim(), encoder.encode(rawPassword), role);
    }

    public void changePassword(AppUser user, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 4)
            throw new IllegalArgumentException("Password must be at least 4 characters");
        user.setPassword(encoder.encode(rawPassword));
        users.save(user);
    }

    public boolean matches(AppUser user, String rawPassword) {
        return encoder.matches(rawPassword, user.getPassword());
    }
}
