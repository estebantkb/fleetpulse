package com.fleetpulse.coreapi.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRealmRoleConverterTests {

    private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

    @Test
    void convertsRealmRolesToSpringRoleAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .claim("realm_access", Map.of("roles", List.of("ACCOUNT_ADMIN", "DRIVER")))
                .build();

        assertThat(converter.convert(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ACCOUNT_ADMIN", "ROLE_DRIVER");
    }

    @Test
    void returnsEmptyListWhenRealmAccessClaimIsMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .build();

        assertThat(converter.convert(jwt)).isEmpty();
    }

    @Test
    void returnsEmptyListWhenRealmAccessOrRolesIsNotAList() {
        Jwt nonMapRealmAccess = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .claim("realm_access", "ACCOUNT_ADMIN")
                .build();
        Jwt nonListRoles = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .claim("realm_access", Map.of("roles", "ACCOUNT_ADMIN"))
                .build();
        Jwt missingRolesKey = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("admin-a")
                .claim("realm_access", Map.of("other", List.of("ACCOUNT_ADMIN")))
                .build();

        assertThat(converter.convert(nonMapRealmAccess)).isEmpty();
        assertThat(converter.convert(nonListRoles)).isEmpty();
        assertThat(converter.convert(missingRolesKey)).isEmpty();
    }
}
