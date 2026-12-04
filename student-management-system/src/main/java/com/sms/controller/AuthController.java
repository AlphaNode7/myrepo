package com.sms.controller;

import com.sms.model.AppUser;
import com.sms.repository.AppUserRepository;
import com.sms.service.UserAccountService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class AuthController {

    private final AppUserRepository users;
    private final UserAccountService accounts;

    public AuthController(AppUserRepository users, UserAccountService accounts) {
        this.users = users;
        this.accounts = accounts;
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        if (auth != null && auth.isAuthenticated()) return "redirect:/";
        return "login";
    }

    @GetMapping("/")
    public String home(Authentication auth) {
        if (auth == null) return "redirect:/login";
        for (var a : auth.getAuthorities()) {
            switch (a.getAuthority()) {
                case "ROLE_ADMIN": return "redirect:/admin";
                case "ROLE_TEACHER": return "redirect:/teacher";
                case "ROLE_STUDENT": return "redirect:/student";
                default: break;
            }
        }
        return "redirect:/login";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    @GetMapping("/account/password")
    public String passwordForm() {
        return "change-password";
    }

    @PostMapping("/account/password")
    public String changePassword(Principal principal,
                                 @RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes ra) {
        AppUser user = users.findByUsername(principal.getName()).orElseThrow();
        try {
            if (!accounts.matches(user, currentPassword))
                throw new IllegalArgumentException("Current password is incorrect");
            if (!newPassword.equals(confirmPassword))
                throw new IllegalArgumentException("New passwords do not match");
            accounts.changePassword(user, newPassword);
            ra.addFlashAttribute("success", "Password changed successfully");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/account/password";
    }
}
