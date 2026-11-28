package com.klu.services.controller;

import com.klu.services.exception.ResourceNotFoundException;
import com.klu.services.repo.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/profile")
public class ProfileController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/{username}")
    public ResponseEntity<?> getProfile(@PathVariable String username, @AuthenticationPrincipal Jwt jwt) {
        requireOwnProfile(username, jwt);
        return userRepository.findByUsername(username)
                .map(user -> {
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("id", user.getId());
                    profile.put("username", user.getUsername());
                    profile.put("email", user.getEmail());
                    profile.put("role", user.getRole());
                    return ResponseEntity.ok(profile);
                })
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
    }

    @PutMapping("/{username}")
    public ResponseEntity<?> updateProfile(
            @PathVariable String username,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Jwt jwt) {
        requireOwnProfile(username, jwt);
        return userRepository.findByUsername(username)
                .map(user -> {
                    if (body.containsKey("email")) {
                        user.setEmail(body.get("email"));
                    }
                    userRepository.save(user);
                    Map<String, Object> response = new HashMap<>();
                    response.put("message", "Profile updated successfully");
                    response.put("username", user.getUsername());
                    response.put("email", user.getEmail());
                    return ResponseEntity.ok(response);
                })
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
    }

    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteProfile(
            @PathVariable String username,
            @AuthenticationPrincipal Jwt jwt) {
        requireOwnProfile(username, jwt);
        return userRepository.findByUsername(username)
                .map(user -> {
                    userRepository.delete(user);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
    }

    private void requireOwnProfile(String username, Jwt jwt) {
        if (jwt == null || !username.equals(jwt.getSubject())) {
            throw new AccessDeniedException("You can only access your own profile");
        }
    }
}
