package com.fleetpulse.coreapi.commands.application;

import com.fleetpulse.coreapi.commands.application.port.LoadCommandPort;
import com.fleetpulse.coreapi.commands.application.port.SendToDevicePort;
import com.fleetpulse.coreapi.commands.domain.Actor;
import com.fleetpulse.coreapi.commands.domain.CommandException;
import com.fleetpulse.coreapi.commands.domain.CommandPolicy;
import com.fleetpulse.coreapi.commands.domain.CommandStatus;
import com.fleetpulse.coreapi.commands.domain.CommandTarget;
import com.fleetpulse.coreapi.commands.domain.CommandType;
import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

import java.util.List;
import java.util.UUID;

/** Use cases of US-12: send, list, cancel and reconfirm commands, and apply the device answer. */
public class VehicleCommandService {

    private final CommandContext context;
    private final LoadCommandPort commands;
    private final SendToDevicePort device;

    public VehicleCommandService(CommandContext context, LoadCommandPort commands, SendToDevicePort device) {
        this.context = context;
        this.commands = commands;
        this.device = device;
    }

    public List<VehicleCommand> list(UUID userId, UUID vehicleId) {
        CommandPolicy.checkCanView(context.actor(userId), context.target(vehicleId));
        return commands.findByVehicle(vehicleId);
    }

    public VehicleCommand send(UUID userId, UUID vehicleId, CommandType type, String reason, int confirmations) {
        Actor actor = context.actor(userId);
        CommandTarget target = context.target(vehicleId);
        CommandPolicy.checkCanCommand(actor, target);

        VehicleCommand command = VehicleCommand.request(target, type, userId, reason, confirmations,
                context.liveState(vehicleId), context.now());
        context.record(command, userId);
        sendIfAuthorized(command);
        return command;
    }

    public VehicleCommand cancel(UUID userId, UUID vehicleId, UUID commandId) {
        VehicleCommand command = commandOfVehicle(userId, vehicleId, commandId);
        command.cancel(context.now());
        context.record(command, userId);
        return command;
    }

    public VehicleCommand reconfirm(UUID userId, UUID vehicleId, UUID commandId) {
        VehicleCommand command = commandOfVehicle(userId, vehicleId, commandId);
        command.reconfirm(context.liveState(vehicleId), context.now());
        context.record(command, userId);
        sendIfAuthorized(command);
        return command;
    }

    /**
     * Answer of the GPS device. A repeated or late answer is ignored and leaves no audit event.
     *
     * @return the command, unchanged when it was already final
     */
    public VehicleCommand applyDeviceResult(UUID commandId, boolean accepted) {
        VehicleCommand command = commands.findById(commandId)
                .orElseThrow(() -> CommandException.notFound("COMMAND_NOT_FOUND", "Command not found"));
        if (command.applyDeviceResult(accepted, context.now())) {
            context.record(command, command.userId());
        }
        return command;
    }

    /**
     * Checks the safe parked state of every pending engine stop and notifies the user when the
     * reconfirmation becomes possible or stops being possible.
     *
     * @return how many commands changed
     */
    public int refreshSafeParking() {
        int changed = 0;
        for (VehicleCommand command : commands.findAwaitingSafeParking()) {
            if (command.refreshSafeParking(context.liveState(command.vehicleId()), context.now())) {
                context.publish(command);
                changed++;
            }
        }
        return changed;
    }

    /**
     * PENDING engine stop created when an approver accepts a driver request (RN-24). The caller
     * has already checked that the approver can command the vehicle.
     */
    VehicleCommand startApprovedStop(Actor approver, CommandTarget target, EngineRequest request) {
        VehicleCommand command = VehicleCommand.fromApprovedRequest(target, request, approver.userId(),
                context.liveState(target.vehicleId()), context.now());
        context.record(command, approver.userId());
        return command;
    }

    private VehicleCommand commandOfVehicle(UUID userId, UUID vehicleId, UUID commandId) {
        CommandPolicy.checkCanCommand(context.actor(userId), context.target(vehicleId));
        return commands.findById(commandId)
                .filter(command -> command.vehicleId().equals(vehicleId))
                .orElseThrow(() -> CommandException.notFound("COMMAND_NOT_FOUND", "Command not found"));
    }

    private void sendIfAuthorized(VehicleCommand command) {
        if (command.status() == CommandStatus.SENT) {
            device.send(command);
        }
    }
}
