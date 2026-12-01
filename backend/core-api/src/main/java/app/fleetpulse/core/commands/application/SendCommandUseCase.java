package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.SendToDevicePort;
import app.fleetpulse.core.commands.domain.CommandPolicy;
import app.fleetpulse.core.commands.domain.CommandStatus;
import app.fleetpulse.core.commands.domain.CommandTarget;
import app.fleetpulse.core.commands.domain.CommandType;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;
import java.util.UUID;

/**
 * US-12: an authorized user sends an engine or door command. An engine stop stays PENDING until
 * the vehicle is safely parked and the user reconfirms; the other commands go to the device at once.
 */
public class SendCommandUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final SendToDevicePort device;
    private final Clock clock;

    public SendCommandUseCase(CommandLookup lookup, CommandJournal journal, SendToDevicePort device, Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.device = device;
        this.clock = clock;
    }

    public VehicleCommand send(UUID userId, UUID vehicleId, CommandType type, String reason, int confirmations) {
        CommandTarget vehicle = lookup.vehicle(vehicleId);
        CommandPolicy.checkCanCommand(lookup.actor(userId), vehicle);

        VehicleCommand command = VehicleCommand.request(vehicle, type, userId, reason, confirmations,
                lookup.liveState(vehicleId), clock.instant());
        journal.record(command, userId);
        if (command.status() == CommandStatus.SENT) {
            device.send(command);
        }
        return command;
    }
}
