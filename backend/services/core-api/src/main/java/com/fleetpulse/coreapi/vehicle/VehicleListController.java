package com.fleetpulse.coreapi.vehicle;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class VehicleListController {
    static final String PATH = "/api/v1/vehicles";
    private static final Duration ONLINE_WINDOW = Duration.ofSeconds(30);

    private final VehicleQuery vehicles;
    private final StringRedisTemplate redis;

    VehicleListController(VehicleQuery vehicles, StringRedisTemplate redis) {
        this.vehicles = vehicles;
        this.redis = redis;
    }

    @GetMapping(PATH)
    List<Vehicle> listVehicles(@AuthenticationPrincipal Jwt token) {
        String subject = token.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Instant now = Instant.now();
        return vehicles.findVisibleTo(subject).stream()
                .map(row -> new Vehicle(row.id(), row.plate(), row.model(), row.driverId(), row.ownerId(),
                        new Device(row.imei(), row.type(), row.ownership(), row.installationStatus()),
                        readLiveState(row.id(), now)))
                .toList();
    }

    private LiveState readLiveState(UUID vehicleId, Instant now) {
        Map<String, String> hash = redis.<String, String>opsForHash()
                .entries("vehicle:" + vehicleId + ":state");
        if (hash.isEmpty()) {
            return null;
        }
        Instant recordedAt = Instant.parse(hash.get("last_seen"));
        boolean online = recordedAt.isAfter(now.minus(ONLINE_WINDOW));
        return new LiveState(Double.parseDouble(hash.get("lat")), Double.parseDouble(hash.get("lng")),
                optionalNumber(hash.get("speed")), optionalNumber(hash.get("heading")), recordedAt, online);
    }

    private static Double optionalNumber(String value) {
        return value == null ? null : Double.valueOf(value);
    }

    record Vehicle(UUID id, String plate, String model, UUID driverId, UUID ownerId, Device device,
                   @JsonInclude(JsonInclude.Include.NON_NULL) LiveState live) {
    }

    record Device(String imei, String type, String ownership, String installationStatus) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record LiveState(double lat, double lon, Double speed, Double heading, Instant recordedAt, boolean online) {
    }
}
