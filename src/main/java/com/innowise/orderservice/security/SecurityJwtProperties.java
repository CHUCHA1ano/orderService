package com.innowise.orderservice.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Expected token issuer and audience. Both are validated on every request:
 * a valid signature alone is not enough, the token must have been issued for
 * this realm and for the jACApp API.
 */
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record SecurityJwtProperties(
        @NotBlank(message = "JWT issuer must be configured") String issuer,
        @NotBlank(message = "JWT audience must be configured") String audience) {
}
