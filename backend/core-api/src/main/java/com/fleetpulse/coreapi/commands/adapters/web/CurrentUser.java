package com.fleetpulse.coreapi.commands.adapters.web;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;
import java.util.UUID;

/**
 * Reads the Keycloak user id ({@code sub}) from the bearer token the API gateway forwards.
 *
 * <p>The gateway already rejects tokens with a bad signature or issuer (FTW-50), and the Core API
 * is only reachable through it. FTW-94 adds the resource server check inside the Core API; then
 * this class reads the already validated token instead of decoding it.
 */
@Component
public class CurrentUser {

    private static final String BEARER = "Bearer ";

    private final ObjectMapper json;

    public CurrentUser(ObjectMapper json) {
        this.json = json;
    }

    public UUID id(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            throw new UnauthenticatedException();
        }
        String[] parts = authorization.substring(BEARER.length()).split("\\.", -1);
        if (parts.length != 3) {
            throw new UnauthenticatedException();
        }
        try {
            JsonNode claims = json.readTree(Base64.getUrlDecoder().decode(parts[1]));
            return UUID.fromString(claims.path("sub").asString());
        } catch (RuntimeException e) {
            throw new UnauthenticatedException();
        }
    }

    /** Answered as 401 by {@link CommandErrorHandler}. */
    static class UnauthenticatedException extends RuntimeException {

        UnauthenticatedException() {
            super("A valid bearer token is required");
        }
    }
}
