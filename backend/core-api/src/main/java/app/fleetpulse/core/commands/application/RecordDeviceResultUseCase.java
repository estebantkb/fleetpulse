package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/**
 * Answer of the GPS device. Only this answer confirms a command; a repeated or late answer
 * leaves the command and the audit log unchanged (RN-10).
 */
public class RecordDeviceResultUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final Clock clock;

    public RecordDeviceResultUseCase(CommandLookup lookup, CommandJournal journal, Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.clock = clock;
    }

    public VehicleCommand record(UUID commandId, boolean accepted) {
        VehicleCommand command = lookup.command(commandId);
        if (command.applyDeviceResult(accepted, clock.instant())) {
            journal.record(command, command.userId());
        }
        return command;
    }
}
