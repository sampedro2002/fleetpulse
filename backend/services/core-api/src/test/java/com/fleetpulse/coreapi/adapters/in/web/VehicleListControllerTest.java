package com.fleetpulse.coreapi.adapters.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fleetpulse.coreapi.application.usecase.ListVisibleVehiclesUseCase;
import com.fleetpulse.coreapi.domain.vehicle.GpsDeviceInfo;
import com.fleetpulse.coreapi.domain.vehicle.VehicleSummary;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/**
 * Unit tests of the controller (FTW-55): the method is called directly, without Spring MVC or
 * security filters. The use case returns one vehicle and no live state.
 */
class VehicleListControllerTest {

    private final VehicleListController controller = new VehicleListController(new ListVisibleVehiclesUseCase(
            subject -> List.of(new VehicleSummary(UUID.randomUUID(), "A-001", "Hilux", null, null,
                    new GpsDeviceInfo("111", "PHONE", "BOUGHT", "INSTALLED"))),
            (id, now) -> Optional.empty(),
            Clock.systemUTC()));

    @Test
    void tokenWithoutSubjectIsUnauthorized() {
        assertUnauthorized(token(null));
    }

    @Test
    void tokenWithBlankSubjectIsUnauthorized() {
        assertUnauthorized(token(" "));
    }

    @Test
    void vehicleWithoutLiveStateIsReturnedWithoutLive() {
        List<VehicleListController.VehicleResponse> response = controller.listVehicles(token("admin-a"));

        assertThat(response).singleElement().satisfies(vehicle -> {
            assertThat(vehicle.plate()).isEqualTo("A-001");
            assertThat(vehicle.device().type()).isEqualTo("PHONE");
            assertThat(vehicle.live()).isNull();
        });
    }

    private void assertUnauthorized(Jwt token) {
        assertThatThrownBy(() -> controller.listVehicles(token))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    private static Jwt token(String subject) {
        // A Jwt needs at least one claim; "scope" stands in when the subject is missing.
        Jwt.Builder builder = Jwt.withTokenValue("test-token").header("alg", "RS256").claim("scope", "fleet");
        return subject == null ? builder.build() : builder.subject(subject).build();
    }
}
