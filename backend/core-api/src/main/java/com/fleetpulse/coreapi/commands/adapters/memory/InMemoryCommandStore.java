package com.fleetpulse.coreapi.commands.adapters.memory;

import com.fleetpulse.coreapi.commands.application.port.LoadCommandPort;
import com.fleetpulse.coreapi.commands.application.port.SaveCommandPort;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Temporary store of {@code vehicle_command} until the Core API is connected to PostgreSQL (FTW-43). */
public class InMemoryCommandStore implements SaveCommandPort, LoadCommandPort {

    private final Map<UUID, VehicleCommand> commands = new ConcurrentHashMap<>();

    @Override
    public void save(VehicleCommand command) {
        commands.put(command.id(), command);
    }

    @Override
    public Optional<VehicleCommand> findById(UUID commandId) {
        return Optional.ofNullable(commands.get(commandId));
    }

    @Override
    public List<VehicleCommand> findByVehicle(UUID vehicleId) {
        return commands.values().stream()
                .filter(command -> command.vehicleId().equals(vehicleId))
                .sorted(Comparator.comparing(VehicleCommand::createdAt).reversed())
                .toList();
    }

    @Override
    public List<VehicleCommand> findAwaitingSafeParking() {
        return commands.values().stream().filter(VehicleCommand::awaitsSafeParking).toList();
    }
}
