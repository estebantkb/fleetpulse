package app.fleetpulse.core.commands.domain;

import app.fleetpulse.core.commands.domain.Actor.Role;

/**
 * Who may see, command, request and answer for a vehicle (RN-05, RN-23, RN-24).
 * A vehicle of another account is reported as not found, so its existence never leaks.
 */
public final class CommandPolicy {

    private CommandPolicy() {
    }

    /** Admin of the account, owner of the vehicle or its driver. */
    public static void checkCanView(Actor actor, CommandTarget target) {
        checkSameAccount(actor, target);
        if (!isAdmin(actor) && !isOwner(actor, target) && !isDriver(actor, target)) {
            throw CommandException.forbidden("NOT_YOUR_VEHICLE", "You have no rights on this vehicle");
        }
    }

    /** Admin, owner, or a driver with "Can stop the engine directly"; only Coban vehicles. */
    public static void checkCanCommand(Actor actor, CommandTarget target) {
        checkCanView(actor, target);
        if (actor.role() == Role.DRIVER && !actor.canStopEngineDirectly()) {
            throw CommandException.forbidden("NO_DIRECT_PERMISSION",
                    "You cannot command this vehicle directly; send an engine stop request");
        }
        checkHasCoban(target);
    }

    /** The driver of the vehicle; only Coban vehicles. */
    public static void checkCanRequestStop(Actor actor, CommandTarget target) {
        checkSameAccount(actor, target);
        if (!isDriver(actor, target)) {
            throw CommandException.forbidden("NOT_YOUR_VEHICLE", "Only the driver of this vehicle can send a request");
        }
        checkHasCoban(target);
    }

    /** Admin of the account or owner of the vehicle. */
    public static void checkCanAnswerRequest(Actor actor, CommandTarget target) {
        checkSameAccount(actor, target);
        if (!isAdmin(actor) && !isOwner(actor, target)) {
            throw CommandException.forbidden("NOT_AN_APPROVER", "Only the account admin or the vehicle owner can answer");
        }
    }

    public static boolean canAnswerRequest(Actor actor, CommandTarget target) {
        return actor.accountId().equals(target.accountId()) && (isAdmin(actor) || isOwner(actor, target));
    }

    private static void checkSameAccount(Actor actor, CommandTarget target) {
        if (!actor.accountId().equals(target.accountId())) {
            throw CommandException.notFound("VEHICLE_NOT_FOUND", "Vehicle not found");
        }
    }

    private static void checkHasCoban(CommandTarget target) {
        if (!target.canReceiveCommands()) {
            throw CommandException.unprocessable("PHONE_ONLY_VEHICLE",
                    "A vehicle tracked only by a phone cannot execute commands");
        }
    }

    private static boolean isAdmin(Actor actor) {
        return actor.role() == Role.ACCOUNT_ADMIN;
    }

    private static boolean isOwner(Actor actor, CommandTarget target) {
        return actor.role() == Role.VEHICLE_OWNER && actor.userId().equals(target.ownerId());
    }

    private static boolean isDriver(Actor actor, CommandTarget target) {
        return actor.role() == Role.DRIVER && actor.userId().equals(target.driverId());
    }
}
