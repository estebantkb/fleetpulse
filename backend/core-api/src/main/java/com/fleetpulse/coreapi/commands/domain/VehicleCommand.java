package com.fleetpulse.coreapi.commands.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate root of an engine or door command (RN-09, RN-10).
 *
 * <ul>
 *   <li>ENGINE_STOP needs a reason and two confirmations, is accepted at any speed and stays
 *       PENDING until the vehicle is safely parked and the user reconfirms.</li>
 *   <li>The other commands need one confirmation and go to an online device at once.</li>
 *   <li>Only the device answer confirms a command, and a final state never goes back.</li>
 * </ul>
 */
public final class VehicleCommand {

    private final UUID id;
    private final UUID vehicleId;
    private final UUID accountId;
    private final CommandType type;
    private final UUID userId;
    private final Reason reason;
    private final double speedAtRequest;
    private final UUID engineRequestId;
    private final Instant createdAt;
    private CommandStatus status;
    private boolean reconfirmationRequired;
    private Instant resultAt;

    private VehicleCommand(CommandTarget target, CommandType type, UUID userId, Reason reason,
                           double speedAtRequest, UUID engineRequestId, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.vehicleId = target.vehicleId();
        this.accountId = target.accountId();
        this.type = type;
        this.userId = userId;
        this.reason = reason;
        this.speedAtRequest = speedAtRequest;
        this.engineRequestId = engineRequestId;
        this.createdAt = createdAt;
        this.status = CommandStatus.PENDING;
    }

    /**
     * Creates a command from the user input. Permissions are checked before, with
     * {@link CommandPolicy#checkCanCommand}.
     */
    public static VehicleCommand request(CommandTarget target, CommandType type, UUID userId, String reason,
                                         int confirmations, LiveState live, Instant now) {
        return create(target, type, userId, reason, confirmations, live, null, now);
    }

    /** Creates the PENDING engine stop of an approved {@link EngineRequest} (RN-24). */
    public static VehicleCommand fromApprovedRequest(CommandTarget target, EngineRequest request, UUID approverId,
                                                     LiveState live, Instant now) {
        return create(target, CommandType.ENGINE_STOP, approverId, request.reason().value(),
                CommandType.ENGINE_STOP.requiredConfirmations(), live, request.id(), now);
    }

    private static VehicleCommand create(CommandTarget target, CommandType type, UUID userId, String reasonText,
                                         int confirmations, LiveState live, UUID engineRequestId, Instant now) {
        if (type == null) {
            throw CommandException.invalid("TYPE_REQUIRED", "The command type is required");
        }
        if (confirmations != type.requiredConfirmations()) {
            throw CommandException.invalid("CONFIRMATIONS_REQUIRED",
                    type + " needs " + type.requiredConfirmations() + " confirmation(s)");
        }
        Reason reason = type.reasonRequired() ? new Reason(reasonText) : Reason.optional(reasonText);
        if (!type.waitsForSafeParking() && !live.online()) {
            throw CommandException.unprocessable("DEVICE_OFFLINE", "The GPS device is offline");
        }

        VehicleCommand command = new VehicleCommand(target, type, Objects.requireNonNull(userId), reason,
                live.speedKmh(), engineRequestId, now);
        if (type.waitsForSafeParking()) {
            command.refreshSafeParking(live, now);
        } else {
            command.status = CommandStatus.SENT;
        }
        return command;
    }

    /**
     * Updates {@code reconfirmationRequired} from the live state.
     *
     * @return true when the flag changed and the user must be notified
     */
    public boolean refreshSafeParking(LiveState live, Instant now) {
        if (!awaitsSafeParking()) {
            return false;
        }
        boolean parked = SafeParkedPolicy.isSafelyParked(live, now);
        boolean changed = parked != reconfirmationRequired;
        reconfirmationRequired = parked;
        return changed;
    }

    /** Second confirmation of the engine stop: checks the safe parked state again, then SENT. */
    public void reconfirm(LiveState live, Instant now) {
        if (!awaitsSafeParking()) {
            throw CommandException.conflict("NOT_AWAITING_RECONFIRMATION",
                    "Only a pending engine stop can be reconfirmed");
        }
        if (!SafeParkedPolicy.isSafelyParked(live, now)) {
            throw CommandException.conflict("NOT_SAFELY_PARKED",
                    "The vehicle is not safely parked; the command stays pending");
        }
        status = CommandStatus.SENT;
        reconfirmationRequired = false;
    }

    public void cancel(Instant now) {
        if (status != CommandStatus.PENDING) {
            throw CommandException.conflict("COMMAND_NOT_PENDING", "Only a pending command can be canceled");
        }
        status = CommandStatus.CANCELED;
        reconfirmationRequired = false;
        resultAt = now;
    }

    /**
     * Applies the answer of the GPS device.
     *
     * @return false when the command was already final: a repeated or late answer changes nothing
     */
    public boolean applyDeviceResult(boolean accepted, Instant now) {
        if (status.isFinal()) {
            return false;
        }
        if (status != CommandStatus.SENT) {
            throw CommandException.conflict("COMMAND_NOT_SENT", "The command was not sent to the device");
        }
        status = accepted ? CommandStatus.CONFIRMED : CommandStatus.FAILED;
        resultAt = now;
        return true;
    }

    public boolean awaitsSafeParking() {
        return type.waitsForSafeParking() && status == CommandStatus.PENDING;
    }

    public UUID id() {
        return id;
    }

    public UUID vehicleId() {
        return vehicleId;
    }

    public UUID accountId() {
        return accountId;
    }

    public CommandType type() {
        return type;
    }

    public UUID userId() {
        return userId;
    }

    public Reason reason() {
        return reason;
    }

    public double speedAtRequest() {
        return speedAtRequest;
    }

    public UUID engineRequestId() {
        return engineRequestId;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public CommandStatus status() {
        return status;
    }

    public boolean reconfirmationRequired() {
        return reconfirmationRequired;
    }

    public Instant resultAt() {
        return resultAt;
    }
}
