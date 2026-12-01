package app.fleetpulse.core.commands.adapters.scheduling;

import app.fleetpulse.core.commands.application.ExpireEngineRequestsUseCase;
import app.fleetpulse.core.commands.application.WatchSafeParkingUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodic checks: pending engine stops against the live state (RN-09) and unanswered requests
 * against their 10 minute limit (RN-24). When the tracking module publishes positions, the safe
 * parked check can also run on each position instead of waiting for the next tick.
 */
@Component
class CommandScheduler {

    private final WatchSafeParkingUseCase safeParking;
    private final ExpireEngineRequestsUseCase expiry;

    CommandScheduler(WatchSafeParkingUseCase safeParking, ExpireEngineRequestsUseCase expiry) {
        this.safeParking = safeParking;
        this.expiry = expiry;
    }

    @Scheduled(fixedDelayString = "${fleetpulse.commands.check-interval-ms:2000}")
    void check() {
        safeParking.check();
        expiry.expireDue();
    }
}
