package com.project.authserver.controller;


import com.project.authserver.dto.TokenRequest;
import com.project.authserver.dto.TokenResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/internal/token")
public class TokenIssuanceController {
    private final JwtEncoder jwtEncoder;

    public TokenIssuanceController(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }
    @PostMapping
    public ResponseEntity<TokenResponse> issueToken(@RequestBody TokenRequest request) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("http://localhost:9000")
                .subject(request.getSubject())
                .claim("role", request.getRole())
                .claim("name", request.getName())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .build();

        String token = jwtEncoder
                .encode(JwtEncoderParameters.from(claims))
                .getTokenValue();

        return ResponseEntity.ok(new TokenResponse(token));
    }
}
