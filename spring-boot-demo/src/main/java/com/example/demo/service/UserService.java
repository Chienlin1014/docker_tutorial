package com.example.demo.service;

import com.example.demo.model.Session;
import com.example.demo.model.User;
import com.example.demo.repository.SessionRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;

    public UserService(UserRepository userRepository, SessionRepository sessionRepository) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }

    // ===== User operations (PostgreSQL) =====

    @Cacheable(value = "users", key = "#id")
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public User createUser(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
        return userRepository.save(new User(username, email));
    }

    @Transactional
    @CacheEvict(value = "users", key = "#id")
    public Optional<User> updateUser(Long id, String username, String email) {
        return userRepository.findById(id).map(user -> {
            if (username != null) user.setUsername(username);
            if (email != null) user.setEmail(email);
            return userRepository.save(user);
        });
    }

    @Transactional
    @CacheEvict(value = "users", key = "#id")
    public void deleteUser(Long id) {
        sessionRepository.deleteByUserId(id);
        userRepository.deleteById(id);
    }

    // ===== Session operations (MongoDB) =====

    public Session createSession(Long userId, String device, String ipAddress) {
        String token = UUID.randomUUID().toString();
        Session session = new Session(userId, token, device, ipAddress);
        return sessionRepository.save(session);
    }

    public List<Session> getUserSessions(Long userId) {
        return sessionRepository.findByUserId(userId);
    }

    public void deleteSession(String sessionId) {
        sessionRepository.deleteById(sessionId);
    }
}
