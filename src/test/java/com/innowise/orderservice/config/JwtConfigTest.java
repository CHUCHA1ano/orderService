package com.innowise.orderservice.config;

import com.innowise.orderservice.security.SecurityJwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtConfigTest {

    private static final String ISSUER = "http://localhost:8180/realms/jacapp";
    private static final String AUDIENCE = "jacapp-api";

    private final OAuth2TokenValidator<Jwt> validator = new JwtConfig(
            new SecurityJwtProperties(ISSUER, AUDIENCE)).jwtValidator();

    private static Jwt jwt(String issuer, List<String> audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuer(issuer)
                .audience(audience)
                .issuedAt(Instant.now().minusSeconds(60))
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }

    @Test
    void acceptsTokenFromConfiguredIssuerWithApiAudience() {
        OAuth2TokenValidatorResult result = validator.validate(
                jwt(ISSUER, List.of(AUDIENCE, "account")));

        assertFalse(result.hasErrors());
    }

    @Test
    void rejectsTokenWithoutExpectedAudience() {
        OAuth2TokenValidatorResult result = validator.validate(
                jwt(ISSUER, List.of("account")));

        assertTrue(result.hasErrors());
    }

    @Test
    void rejectsTokenFromAnotherIssuerEvenWithValidAudience() {
        OAuth2TokenValidatorResult result = validator.validate(
                jwt("http://evil.example/realms/jacapp", List.of(AUDIENCE)));

        assertTrue(result.hasErrors());
    }

    @Test
    void rejectsTokenWithoutAudienceClaim() {
        OAuth2TokenValidatorResult result = validator.validate(
                Jwt.withTokenValue("token")
                        .header("alg", "none")
                        .issuer(ISSUER)
                        .issuedAt(Instant.now().minusSeconds(60))
                        .expiresAt(Instant.now().plusSeconds(300))
                        .build());

        assertTrue(result.hasErrors());
    }
}
