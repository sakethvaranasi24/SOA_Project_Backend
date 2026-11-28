package com.klu.services.controller;

import com.klu.services.dto.AuthRequest;
import com.klu.services.dto.AuthResponse;
import com.klu.services.dto.RegisterRequest;
import com.klu.services.model.User;
import com.klu.services.repo.UserRepository;
import com.klu.services.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(errorBody(HttpStatus.CONFLICT, "Username already exists"));
        }

        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .role("ROLE_CANDIDATE")
                .build();

        User savedUser = userRepository.save(user);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "User registered successfully");
        response.put("userId", savedUser.getId());
        response.put("username", savedUser.getUsername());
        response.put("role", savedUser.getRole());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {
        Optional<User> userOpt = userRepository.findByUsername(request.getUsername().trim());

        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(errorBody(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        }

        User user = userOpt.get();
        String storedPassword = user.getPassword();
        boolean encodedPassword = storedPassword != null && storedPassword.matches("^\\$2[aby]\\$\\d{2}\\$.*$");
        boolean passwordMatches;
        if (encodedPassword) {
            passwordMatches = passwordEncoder.matches(request.getPassword(), storedPassword);
        } else {
            passwordMatches = storedPassword != null && MessageDigest.isEqual(
                    request.getPassword().getBytes(StandardCharsets.UTF_8),
                    storedPassword.getBytes(StandardCharsets.UTF_8));
            if (passwordMatches) {
                user.setPassword(passwordEncoder.encode(request.getPassword()));
                user = userRepository.save(user);
            }
        }
        if (!passwordMatches) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(errorBody(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        }

        String role = user.getRole();
        String token = jwtUtil.generateToken(user.getUsername(), role, user.getId());

        AuthResponse response = AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(role)
                .message("Authentication successful. JWT Token generated.")
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(@RequestHeader("Authorization") String authHeader) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
                result.put("valid", false);
                result.put("error", "Missing or invalid Authorization header");
                result.put("timestamp", Instant.now());
                result.put("status", HttpStatus.UNAUTHORIZED.value());
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
            }

            String token = authHeader.substring(7);
            Claims claims = jwtUtil.validateAndExtractClaims(token);

            result.put("valid", true);
            result.put("username", claims.getSubject());
            result.put("role", claims.get("role"));
            result.put("userId", claims.get("userId"));
            return ResponseEntity.ok(result);
        } catch (JwtException | IllegalArgumentException e) {
            result.put("valid", false);
            result.put("error", "Invalid or expired token");
            result.put("timestamp", Instant.now());
            result.put("status", HttpStatus.UNAUTHORIZED.value());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }
    }

    private Map<String, Object> errorBody(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now());
        body.put("status", status.value());
        body.put("error", message);
        body.put("message", message);
        return body;
    }
}
