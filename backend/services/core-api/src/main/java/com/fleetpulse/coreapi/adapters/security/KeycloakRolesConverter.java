package com.fleetpulse.coreapi.adapters.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Turns the Keycloak realm roles of the token ({@code realm_access.roles}) into Spring
 * authorities: {@code ACCOUNT_ADMIN} becomes {@code ROLE_ACCOUNT_ADMIN}, and so on.
 *
 * <p>Only the three FleetPulse roles of Confluence 7.1 are kept. Keycloak also adds roles such as
 * {@code offline_access} or {@code default-roles-fleetpulse}; they never become authorities.
 */
class KeycloakRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    static final Set<String> FLEETPULSE_ROLES = Set.of("ACCOUNT_ADMIN", "VEHICLE_OWNER", "DRIVER");

    private static final String REALM_ACCESS = "realm_access";
    private static final String ROLES = "roles";
    private static final String PREFIX = "ROLE_";

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS);
        if (realmAccess == null || !(realmAccess.get(ROLES) instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(FLEETPULSE_ROLES::contains)
                .distinct()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority(PREFIX + role))
                .toList();
    }
}
