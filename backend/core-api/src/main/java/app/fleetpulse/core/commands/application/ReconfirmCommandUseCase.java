package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.SendToDevicePort;
import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/** US-12: second confirmation of a pending engine stop; the safe parked state is checked again (RN-09). */
public class ReconfirmCommandUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final SendToDevicePort device;
    private final Clock clock;

    public ReconfirmCommandUseCase(CommandLookup lookup, CommandJournal journal, SendToDevicePort device,
                                   Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.device = device;
        this.clock = clock;
    }

    public VehicleCommand reconfirm(UUID userId, UUID vehicleId, UUID commandId) {
        CommandPolicy.checkCanCommand(lookup.actor(userId), lookup.vehicle(vehicleId));
        VehicleCommand command = lookup.command(vehicleId, commandId);

        command.reconfirm(lookup.liveState(vehicleId), clock.instant());
        journal.record(command, userId);
        device.send(command);
        return command;
    }
}
