package com.sreeselvanindustries.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Company company,
        Security security,
        Ai ai
) {
    public record Company(
            String name,
            String tagline,
            String address,
            String currency
    ) {
    }

    public record Security(
            Jwt jwt,
            Cors cors
    ) {
    }

    public record Jwt(
            String secret,
            long accessExpirationMs,
            long refreshExpirationMs
    ) {
    }

    public record Cors(
            List<String> allowedOrigins
    ) {
    }

    public record Ai(
            String provider,
            String apiKey,
            String model
    ) {
    }
}
