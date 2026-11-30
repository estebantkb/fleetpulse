package com.fleetpulse.coreapi.commands.adapters.memory;

import com.fleetpulse.coreapi.commands.application.port.LoadActorPort;
import com.fleetpulse.coreapi.commands.application.port.LoadCommandTargetPort;
import com.fleetpulse.coreapi.commands.application.port.LoadLiveStatePort;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.CommandTarget;
import com.fleetpulse.coreapi.commands.domain.LiveState;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Users, vehicles and live states the commands module reads. It stands in for the users, fleet and
 * tracking modules until they exist; each of them will implement its own port.
 */
public class InMemoryFleetDirectory implements LoadActorPort, LoadCommandTargetPort, LoadLiveStatePort {

    private final Map<UUID, Actor> actors = new ConcurrentHashMap<>();
    private final Map<UUID, CommandTarget> targets = new ConcurrentHashMap<>();
    private final Map<UUID, LiveState> liveStates = new ConcurrentHashMap<>();

    public void putActor(Actor actor) {
        actors.put(actor.userId(), actor);
    }

    public void putTarget(CommandTarget target) {
        targets.put(target.vehicleId(), target);
    }

    public void putLiveState(UUID vehicleId, LiveState state) {
        liveStates.put(vehicleId, state);
    }

    @Override
    public Optional<Actor> loadActor(UUID userId) {
        return Optional.ofNullable(actors.get(userId));
    }

    @Override
    public Optional<CommandTarget> loadTarget(UUID vehicleId) {
        return Optional.ofNullable(targets.get(vehicleId));
    }

    @Override
    public LiveState loadLiveState(UUID vehicleId) {
        return liveStates.getOrDefault(vehicleId, LiveState.unknown());
    }
}
