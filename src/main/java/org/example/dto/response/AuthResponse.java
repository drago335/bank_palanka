package org.example.dto.response;

public class AuthResponse {

    private String token;
    private String username;
    private String role;
    private String defaultIban;

    public AuthResponse() {
    }

    public AuthResponse(String token,String username, String role, String defaultIban) {
        this.token = token;
        this.username = username;
        this.role = role;
        this.defaultIban = defaultIban;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getDefaultIban() {
        return defaultIban;
    }

    public void setDefaultIban(String defaultIban) {
        this.defaultIban = defaultIban;
    }
}
