package app.fleetpulse.core.commands.adapters.persistence;

import app.fleetpulse.core.commands.application.port.LoadActorPort;
import app.fleetpulse.core.commands.application.port.LoadVehiclePort;
import app.fleetpulse.core.commands.application.port.LoadLiveStatePort;
import app.fleetpulse.core.commands.domain.Actor;
import app.fleetpulse.core.commands.domain.CommandTarget;
import app.fleetpulse.core.commands.domain.LiveState;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Users, vehicles and live states the commands module reads. It stands in for the users, fleet and
 * tracking modules until they exist; each of them will implement its own port.
 */
public class InMemoryFleetDirectory implements LoadActorPort, LoadVehiclePort, LoadLiveStatePort {

    private final Map<UUID, Actor> actors = new ConcurrentHashMap<>();
    private final Map<UUID, CommandTarget> vehicles = new ConcurrentHashMap<>();
    private final Map<UUID, LiveState> liveStates = new ConcurrentHashMap<>();

    public void putActor(Actor actor) {
        actors.put(actor.userId(), actor);
    }

    public void putVehicle(CommandTarget target) {
        vehicles.put(target.vehicleId(), target);
    }

    public void putLiveState(UUID vehicleId, LiveState state) {
        liveStates.put(vehicleId, state);
    }

    @Override
    public Optional<Actor> loadActor(UUID userId) {
        return Optional.ofNullable(actors.get(userId));
    }

    @Override
    public Optional<CommandTarget> loadVehicle(UUID vehicleId) {
        return Optional.ofNullable(vehicles.get(vehicleId));
    }

    @Override
    public LiveState loadLiveState(UUID vehicleId) {
        return liveStates.getOrDefault(vehicleId, LiveState.unknown());
    }
}
