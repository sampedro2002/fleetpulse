package com.fleetpulse.coreapi.adapters.in.web;

import com.fleetpulse.coreapi.application.usecase.RegisterVehicleUseCase;
import com.fleetpulse.coreapi.application.usecase.VehicleRegistrationRejected;
import com.fleetpulse.coreapi.domain.vehicle.NewVehicle;
import com.fleetpulse.coreapi.domain.vehicle.VehicleSummary;
import com.fleetpulse.coreapi.domain.vehicle.VehicleWithLiveState;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code POST /api/v1/vehicles} of the contract ({@code createVehicle}), FTW-116. */
// shortcut: hand-written controllers, switch to generated interfaces when the contract codegen is wired into Gradle
@RestController
class VehicleRegistrationController {

    private static final Logger log = LoggerFactory.getLogger(VehicleRegistrationController.class);

    private final RegisterVehicleUseCase registerVehicle;

    VehicleRegistrationController(RegisterVehicleUseCase registerVehicle) {
        this.registerVehicle = registerVehicle;
    }

    @PostMapping(VehicleListController.PATH)
    @ResponseStatus(HttpStatus.CREATED)
    VehicleListController.VehicleResponse register(@AuthenticationPrincipal Jwt token,
                                                   @Valid @RequestBody VehicleRequest body) {
        VehicleSummary saved = registerVehicle.register(token.getSubject(), body.toNewVehicle());
        log.info("Vehicle registered user={} vehicle={}", token.getSubject(), saved.id());
        return VehicleListController.toResponse(new VehicleWithLiveState(saved, null));
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> rejected(VehicleRegistrationRejected rejection, Principal user) {
        log.info("Vehicle rejected user={} reason={}", user.getName(), rejection.reason());
        return switch (rejection.reason()) {
            case NO_ACCOUNT -> error(HttpStatus.FORBIDDEN, rejection, "Your user has no account");
            case DEVICE_NOT_ALLOWED -> error(HttpStatus.BAD_REQUEST, rejection,
                    "Fleet and Business plans need a Coban GPS device");
            case UNKNOWN_USER -> error(HttpStatus.BAD_REQUEST, rejection,
                    "The driver or owner is not a user of this account");
            case PLAN_LIMIT_REACHED -> error(HttpStatus.PAYMENT_REQUIRED, rejection,
                    "The plan has no room for another vehicle; change the plan to add more");
            case PLATE_TAKEN -> error(HttpStatus.CONFLICT, rejection, "The plate is already registered");
            case IMEI_TAKEN -> error(HttpStatus.CONFLICT, rejection, "The IMEI is already registered");
        };
    }

    private static ResponseEntity<ErrorResponse> error(HttpStatus status, VehicleRegistrationRejected rejection,
                                                       String message) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(rejection.reason().name(), message, rejection.details()));
    }

    /** {@code VehicleInput} of the contract. */
    record VehicleRequest(@NotBlank @Size(max = 20) String plate,
                          @NotBlank @Size(max = 100) String model,
                          UUID driverId,
                          UUID ownerId,
                          @NotNull @Valid DeviceRequest device) {

        NewVehicle toNewVehicle() {
            return new NewVehicle(plate, model, driverId, ownerId, device.imei(), device.type(), device.ownership());
        }
    }

    record DeviceRequest(@NotBlank @Size(max = 20) String imei,
                         @NotNull @Pattern(regexp = "COBAN|PHONE|OSMAND") String type,
                         @NotNull @Pattern(regexp = "BOUGHT|RENTED|CUSTOMER") String ownership) {
    }
}
