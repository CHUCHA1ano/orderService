package com.innowise.orderservice.config;

import com.innowise.orderservice.security.SecurityJwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.List;

/**
 * Adds issuer and audience checks on top of the default signature/timestamp
 * validation. The JWK set URI is used directly so the service does not need a
 * reachable issuer at startup (unlike issuer-uri discovery).
 */
@Configuration
@RequiredArgsConstructor
public class JwtConfig {

    private static final String AUDIENCE_CLAIM = "aud";

    private final SecurityJwtProperties properties;

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(jwtValidator());
        return decoder;
    }

    @Bean
    public OAuth2TokenValidator<Jwt> jwtValidator() {
        OAuth2TokenValidator<Jwt> issuer =
                JwtValidators.createDefaultWithIssuer(properties.issuer());
        OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                AUDIENCE_CLAIM,
                audiences -> audiences != null && audiences.contains(properties.audience()));
        return new DelegatingOAuth2TokenValidator<>(issuer, audience);
    }
}
