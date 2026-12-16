package com.medivoice.controller;

import com.medivoice.dto.Dtos.*;
import com.medivoice.entity.User;
import com.medivoice.exception.ApiException;
import com.medivoice.repository.UserRepository;
import com.medivoice.service.AuthService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthenticationManager authManager;
    private final UserRepository users;

    public AuthController(AuthService authService, AuthenticationManager authManager, UserRepository users) {
        this.authService = authService; this.authManager = authManager; this.users = users;
    }

    private Map<String, Object> profile(User u) {
        return Map.of("id", u.getId(), "fullName", u.getFullName(), "email", u.getEmail(), "role", u.getRole().name());
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(profile(authService.register(r)));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest r, HttpServletRequest req, HttpServletResponse res) {
        Authentication auth;
        try {
            auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(r.email().trim().toLowerCase(), r.password()));
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        if (req.getSession(false) != null) req.changeSessionId();     // prevent session fixation
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        new HttpSessionSecurityContextRepository().saveContext(ctx, req, res);
        return profile(users.findByEmail(auth.getName()).orElseThrow());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
        SecurityContextHolder.clearContext();
        return Map.of("message", "Signed out.");
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        return profile(users.findByEmail(auth.getName()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again.")));
    }
}
