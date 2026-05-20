package org.example.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.example.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final String adminUsername;
    private final String adminPassword;

    public AuthController(JwtUtil jwtUtil,
                          @Value("${app.security.admin.username}") String adminUsername,
                          @Value("${app.security.admin.password}") String adminPassword) {
        this.jwtUtil = jwtUtil;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    @PostMapping("/login")
    @Operation(summary = "Login with username and password to receive a JWT token")
    public ResponseEntity<?> login(@RequestBody LoginRequest req) {
        if (adminUsername.equals(req.username()) && adminPassword.equals(req.password())) {
            String token = jwtUtil.generateToken(req.username(), 3600_000); // 1h
            return ResponseEntity.ok(Map.of("access_token", token, "token_type", "Bearer", "expires_in", 3600));
        }
        return ResponseEntity.status(401).body(Map.of("error", "invalid_credentials"));
    }
}
