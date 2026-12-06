package com.example.auction.controller;

import com.example.auction.model.AppUser;
import com.example.auction.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    public AuthController(UserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }

    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult result, Model model) {
        if (users.existsByUsername(form.getUsername()))
            result.rejectValue("username", "duplicate", "Username is already taken.");
        if (users.existsByEmail(form.getEmail()))
            result.rejectValue("email", "duplicate", "Email is already registered.");
        if (result.hasErrors()) return "register";
        AppUser user = new AppUser();
        user.setUsername(form.getUsername().trim());
        user.setEmail(form.getEmail().trim().toLowerCase());
        user.setPassword(encoder.encode(form.getPassword()));
        users.save(user);
        return "redirect:/login?registered";
    }

    public static class RegistrationForm {
        @NotBlank @Size(min=3, max=80)
        private String username;
        @NotBlank @Email
        private String email;
        @NotBlank @Size(min=6, message="Password must contain at least 6 characters.")
        private String password;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
