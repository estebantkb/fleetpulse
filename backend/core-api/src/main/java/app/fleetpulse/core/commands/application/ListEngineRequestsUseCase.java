package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.LoadEngineRequestPort;
import app.fleetpulse.core.commands.domain.Actor;
import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.EngineRequest;

import java.util.List;
import java.util.UUID;

/** US-13: the waiting requests the user can answer. */
public class ListEngineRequestsUseCase {

    private final CommandLookup lookup;
    private final LoadEngineRequestPort requests;

    public ListEngineRequestsUseCase(CommandLookup lookup, LoadEngineRequestPort requests) {
        this.lookup = lookup;
        this.requests = requests;
    }

    public List<EngineRequest> listWaiting(UUID userId) {
        Actor actor = lookup.actor(userId);
        return requests.findWaiting().stream()
                .filter(request -> CommandPolicy.canAnswerRequest(actor, lookup.vehicle(request.vehicleId())))
                .toList();
    }
}
