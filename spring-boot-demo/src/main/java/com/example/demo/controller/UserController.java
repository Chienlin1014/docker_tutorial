package com.example.demo.controller;

import com.example.demo.model.Session;
import com.example.demo.model.User;
import com.example.demo.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ===== User CRUD =====

    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        return userService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody Map<String, String> body) {
        try {
            String username = body.get("username");
            String email = body.get("email");

            if (username == null || email == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "username and email are required"));
            }

            User user = userService.createUser(username, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return userService.updateUser(id, body.get("username"), body.get("email"))
                .map(user -> ResponseEntity.ok((Object) user))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // ===== Session Management =====

    @PostMapping("/{userId}/sessions")
    public ResponseEntity<Session> createSession(
            @PathVariable Long userId,
            @RequestBody Map<String, String> body) {
        String device = body.getOrDefault("device", "Unknown");
        String ipAddress = body.getOrDefault("ipAddress", "0.0.0.0");
        Session session = userService.createSession(userId, device, ipAddress);
        return ResponseEntity.status(HttpStatus.CREATED).body(session);
    }

    @GetMapping("/{userId}/sessions")
    public List<Session> getUserSessions(@PathVariable Long userId) {
        return userService.getUserSessions(userId);
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        userService.deleteSession(sessionId);
        return ResponseEntity.noContent().build();
    }
}
