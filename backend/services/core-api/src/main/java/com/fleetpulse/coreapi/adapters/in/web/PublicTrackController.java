package com.fleetpulse.coreapi.adapters.in.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fleetpulse.coreapi.application.usecase.ResolvePublicTrackUseCase;
import com.fleetpulse.coreapi.application.usecase.ResolvePublicTrackUseCase.LinkGoneException;
import com.fleetpulse.coreapi.application.usecase.ResolvePublicTrackUseCase.LinkNotFoundException;
import com.fleetpulse.coreapi.domain.tracking.ShareLink;
import com.fleetpulse.coreapi.domain.vehicle.LiveState;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer tracking link, without a Keycloak token (contract {@code paths/public.yaml#/track}).
 * The token in the path is the only credential, so 404 and 410 never say more than the code.
 */
// shortcut: hand-written controllers, switch to generated interfaces when the contract codegen is wired into Gradle
@RestController
public class PublicTrackController {
    public static final String PATH = "/api/public/track/{token}";

    private final ResolvePublicTrackUseCase resolvePublicTrack;

    public PublicTrackController(ResolvePublicTrackUseCase resolvePublicTrack) {
        this.resolvePublicTrack = resolvePublicTrack;
    }

    /** {@code no-store}: the body is a live location, so no shared cache may keep or replay it. */
    @GetMapping(PATH)
    ResponseEntity<PublicTrackResponse> track(@PathVariable String token) {
        ResolvePublicTrackUseCase.PublicTrack track = resolvePublicTrack.execute(token);
        ShareLink link = track.link();
        LiveState live = track.live();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                new PublicTrackResponse(link.kind(), link.plate(), link.tripStatus(), link.expiresAt(),
                        live == null ? null : new LiveStateResponse(live.lat(), live.lon(), live.speed(),
                                live.heading(), live.recordedAt(), live.online())));
    }

    @ExceptionHandler(LinkNotFoundException.class)
    ResponseEntity<Map<String, String>> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("code", "LINK_NOT_FOUND", "message", "This tracking link does not exist"));
    }

    @ExceptionHandler(LinkGoneException.class)
    ResponseEntity<Map<String, String>> gone(LinkGoneException error) {
        return ResponseEntity.status(HttpStatus.GONE)
                .body(Map.of("code", error.reason().name(), "message", "This tracking link is no longer available"));
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record PublicTrackResponse(String kind, String plate, String tripStatus, Instant expiresAt,
                               LiveStateResponse live) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record LiveStateResponse(double lat, double lon, Double speed, Double heading, Instant recordedAt,
                             boolean online) {
    }
}
