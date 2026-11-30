package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/** US-12: a pending command is canceled and can never be sent (RN-10). */
public class CancelCommandUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final Clock clock;

    public CancelCommandUseCase(CommandLookup lookup, CommandJournal journal, Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.clock = clock;
    }

    public VehicleCommand cancel(UUID userId, UUID vehicleId, UUID commandId) {
        CommandPolicy.checkCanCommand(lookup.actor(userId), lookup.vehicle(vehicleId));
        VehicleCommand command = lookup.command(vehicleId, commandId);

        command.cancel(clock.instant());
        journal.record(command, userId);
        return command;
    }
}
