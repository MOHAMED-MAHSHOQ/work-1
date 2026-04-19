package com.project.serviceb.services;

import com.project.serviceb.entity.User;
import com.project.serviceb.repository.UserRepository;
import org.springframework.stereotype.Service;
import com.project.sharedfile.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.Optional;
@Service
public class AuthService{
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    // RestClient that talks to Auth Server's /internal/token endpoint
    private final RestClient authServerClient;

    // @Value reads auth-server.url from application.yml
    public AuthService(UserRepository userRepository,
                       @Value("${auth-server.url}") String authServerUrl) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();

        // Build the credential string: "service-b:service-b-secret" → Base64
        String credentials = Base64.getEncoder()
                .encodeToString("service-b:service-b-secret".getBytes());

        // Pre-configure the RestClient with the Auth Server base URL
        // and HTTP Basic header so every call is automatically authenticated
        this.authServerClient = RestClient.builder()
                .baseUrl(authServerUrl)
                .defaultHeader("Authorization", "Basic " + credentials)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    public AuthResponse register(RegisterRequest request) {
        // Check duplicate email
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            return new AuthResponse(null, null, "Email already registered");
        }

        // Save user with hashed password
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole() != null ? request.getRole().toUpperCase() : "USER");
        userRepository.save(user);

        // Password verified (it's a new user), now ask Auth Server to sign the JWT
        String token = fetchTokenFromAuthServer(user.getEmail(), user.getRole(), user.getName());
        return new AuthResponse(token, user.getRole(), "Registration successful");
    }

    public AuthResponse login(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(request.getEmail());

        // Verify email exists and password matches the stored bcrypt hash
        if (found.isEmpty() ||
                !passwordEncoder.matches(request.getPassword(), found.get().getPassword())) {
            return new AuthResponse(null, null, "Invalid email or password");
        }

        User user = found.get();

        // Service B's job is done — user is verified
        // Now delegate token signing to Auth Server
        String token = fetchTokenFromAuthServer(user.getEmail(), user.getRole(), user.getName());
        return new AuthResponse(token, user.getRole(), "Login successful");
    }

    private String fetchTokenFromAuthServer(String email, String role, String name) {
        // This DTO matches exactly what Auth Server's TokenRequest expects
        TokenRequestBody body = new TokenRequestBody(email, role, name);

        TokenResponseBody response = authServerClient.post()
                .uri("/internal/token")
                .body(body)
                .retrieve()
                .body(TokenResponseBody.class);

        return response != null ? response.getToken() : null;
    }

    // -------------------------------------------------------------------
    // Private DTOs — only used internally in this service for the
    // Auth Server call. These are NOT the shared-dto library classes.
    // -------------------------------------------------------------------

    static class TokenRequestBody {
        private String subject;
        private String role;
        private String name;

        public TokenRequestBody() {}

        public TokenRequestBody(String subject, String role, String name) {
            this.subject = subject;
            this.role = role;
            this.name = name;
        }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    static class TokenResponseBody {
        private String token;

        public TokenResponseBody() {}

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
    }

}
