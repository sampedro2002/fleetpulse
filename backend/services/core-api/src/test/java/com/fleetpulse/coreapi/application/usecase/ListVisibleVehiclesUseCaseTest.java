package com.fleetpulse.coreapi.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fleetpulse.coreapi.domain.vehicle.GpsDeviceInfo;
import com.fleetpulse.coreapi.domain.vehicle.LiveState;
import com.fleetpulse.coreapi.domain.vehicle.VehicleSummary;
import com.fleetpulse.coreapi.domain.vehicle.VehicleWithLiveState;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListVisibleVehiclesUseCaseTest {

    @Test
    void attachesLiveStateWhenPresentAndLeavesNullWhenAbsent() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        LiveState expectedLive = new LiveState(-0.22, -78.49, 42.0, 180.0, now, true);

        List<VehicleSummary> vehicles = List.of(
                new VehicleSummary(firstId, "A-001", "Hilux", null, null,
                        new GpsDeviceInfo("111", "PHONE", "BOUGHT", "INSTALLED")),
                new VehicleSummary(secondId, "A-002", "D-Max", null, null,
                        new GpsDeviceInfo("222", "COBAN", "RENTED", "INSTALLED")));

        ListVisibleVehiclesUseCase useCase = new ListVisibleVehiclesUseCase(
                subject -> vehicles,
                (id, ts) -> id.equals(firstId) ? Optional.of(expectedLive) : Optional.empty(),
                Clock.fixed(now, ZoneOffset.UTC));

        List<VehicleWithLiveState> result = useCase.execute("admin-a");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).live()).isEqualTo(expectedLive);
        assertThat(result.get(1).live()).isNull();
    }
}
