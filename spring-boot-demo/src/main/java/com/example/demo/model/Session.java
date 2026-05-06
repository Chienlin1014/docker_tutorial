package com.example.demo.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "sessions")
public class Session {

    @Id
    private String id;

    @Indexed
    private Long userId;

    private String token;

    private String device;

    private String ipAddress;

    private LocalDateTime loginAt;

    @Indexed(expireAfter = "0s")
    private LocalDateTime expiresAt;

    // Constructors
    public Session() {}

    public Session(Long userId, String token, String device, String ipAddress) {
        this.userId = userId;
        this.token = token;
        this.device = device;
        this.ipAddress = ipAddress;
        this.loginAt = LocalDateTime.now();
        this.expiresAt = LocalDateTime.now().plusHours(24);
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getDevice() { return device; }
    public void setDevice(String device) { this.device = device; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public LocalDateTime getLoginAt() { return loginAt; }
    public void setLoginAt(LocalDateTime loginAt) { this.loginAt = loginAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
