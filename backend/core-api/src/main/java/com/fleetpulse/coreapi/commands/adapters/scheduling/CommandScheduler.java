package com.fleetpulse.coreapi.commands.adapters.scheduling;

import com.fleetpulse.coreapi.commands.application.EngineRequestService;
import com.fleetpulse.coreapi.commands.application.VehicleCommandService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodic checks: pending engine stops against the live state (RN-09) and unanswered requests
 * against their 10 minute limit (RN-24). When the tracking module publishes positions, the safe
 * parked check can also run on each position instead of waiting for the next tick.
 */
@Component
class CommandScheduler {

    private final VehicleCommandService commands;
    private final EngineRequestService requests;

    CommandScheduler(VehicleCommandService commands, EngineRequestService requests) {
        this.commands = commands;
        this.requests = requests;
    }

    @Scheduled(fixedDelayString = "${fleetpulse.commands.check-interval-ms:2000}")
    void check() {
        commands.refreshSafeParking();
        requests.expireDue();
    }
}
