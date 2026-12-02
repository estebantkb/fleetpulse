package com.fleetpulse.coreapi.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * CORS configuration properties bound from {@code fleetpulse.cors.*}.
 */
@ConfigurationProperties("fleetpulse.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
