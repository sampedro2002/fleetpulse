package com.fleetpulse.coreapi.adapters.in.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fleetpulse.coreapi.application.usecase.ListVisibleVehiclesUseCase;
import com.fleetpulse.coreapi.domain.vehicle.LiveState;
import com.fleetpulse.coreapi.domain.vehicle.VehicleSummary;
import com.fleetpulse.coreapi.domain.vehicle.VehicleWithLiveState;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// shortcut: hand-written controllers, switch to generated interfaces when the contract codegen is wired into Gradle
@RestController
public class VehicleListController {
    public static final String PATH = "/api/v1/vehicles";

    private final ListVisibleVehiclesUseCase listVisibleVehicles;

    public VehicleListController(ListVisibleVehiclesUseCase listVisibleVehicles) {
        this.listVisibleVehicles = listVisibleVehicles;
    }

    @GetMapping(PATH)
    List<VehicleResponse> listVehicles(@AuthenticationPrincipal Jwt token) {
        String subject = token.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return listVisibleVehicles.execute(subject).stream()
                .map(VehicleListController::toResponse)
                .toList();
    }

    static VehicleResponse toResponse(VehicleWithLiveState item) {
        VehicleSummary v = item.vehicle();
        LiveState live = item.live();
        return new VehicleResponse(
                v.id(),
                v.plate(),
                v.model(),
                v.driverId(),
                v.ownerId(),
                new DeviceResponse(v.device().imei(), v.device().type(), v.device().ownership(),
                        v.device().installationStatus()),
                live == null ? null : new LiveStateResponse(
                        live.lat(), live.lon(), live.speed(), live.heading(), live.recordedAt(), live.online()));
    }

    record VehicleResponse(UUID id, String plate, String model, UUID driverId, UUID ownerId, DeviceResponse device,
                           @JsonInclude(JsonInclude.Include.NON_NULL) LiveStateResponse live) {
    }

    record DeviceResponse(String imei, String type, String ownership, String installationStatus) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record LiveStateResponse(double lat, double lon, Double speed, Double heading, Instant recordedAt, boolean online) {
    }
}
