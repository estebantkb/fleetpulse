package com.fleetpulse.coreapi.commands.domain;

import org.junit.jupiter.api.Test;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.NOW;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.REASON;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.moving;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.offline;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.parked;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleCommandTest {

    private static VehicleCommand engineStop(LiveState live) {
        return VehicleCommand.request(COBAN_VEHICLE, CommandType.ENGINE_STOP, ADMIN.userId(), REASON, 2, live, NOW);
    }

    private static VehicleCommand sentEngineStop() {
        VehicleCommand command = engineStop(parked());
        command.reconfirm(parked(), NOW);
        return command;
    }

    @Test
    void RN09_engineStopRequiresReason() {
        CommandException error = assertThrows(CommandException.class, () ->
                VehicleCommand.request(COBAN_VEHICLE, CommandType.ENGINE_STOP, ADMIN.userId(), " ", 2, parked(), NOW));

        assertEquals("REASON_REQUIRED", error.code());
    }

    @Test
    void RN09_engineStopRequiresTwoConfirmations() {
        CommandException error = assertThrows(CommandException.class, () ->
                VehicleCommand.request(COBAN_VEHICLE, CommandType.ENGINE_STOP, ADMIN.userId(), REASON, 1, parked(), NOW));

        assertEquals("CONFIRMATIONS_REQUIRED", error.code());
    }

    @Test
    void RN09_engineStopStaysPendingWhileMoving() {
        VehicleCommand command = engineStop(moving());

        assertEquals(CommandStatus.PENDING, command.status());
        assertEquals(60, command.speedAtRequest());
        assertFalse(command.reconfirmationRequired());
        CommandException error = assertThrows(CommandException.class, () -> command.reconfirm(moving(), NOW));
        assertEquals("NOT_SAFELY_PARKED", error.code());
        assertEquals(CommandStatus.PENDING, command.status());
    }

    @Test
    void RN09_engineStopAsksForReconfirmationOnceSafelyParked() {
        VehicleCommand command = engineStop(moving());

        assertTrue(command.refreshSafeParking(parked(), NOW));
        assertTrue(command.reconfirmationRequired());
        assertFalse(command.refreshSafeParking(parked(), NOW), "no second notification for the same state");

        command.reconfirm(parked(), NOW);
        assertEquals(CommandStatus.SENT, command.status());
        assertFalse(command.reconfirmationRequired());
    }

    @Test
    void RN09_reconfirmChecksTheSafeParkedStateAgain() {
        VehicleCommand command = engineStop(parked());
        assertTrue(command.reconfirmationRequired());

        assertThrows(CommandException.class, () -> command.reconfirm(moving(), NOW));
        assertEquals(CommandStatus.PENDING, command.status());
    }

    @Test
    void RN09_doorAndRestoreCommandsNeedOneConfirmationAndIgnoreSpeed() {
        for (CommandType type : new CommandType[] {CommandType.DOORS_LOCK, CommandType.DOORS_UNLOCK, CommandType.ENGINE_RESTORE}) {
            VehicleCommand command = VehicleCommand.request(COBAN_VEHICLE, type, ADMIN.userId(), null, 1, moving(), NOW);

            assertEquals(CommandStatus.SENT, command.status(), type.name());
        }
        assertThrows(CommandException.class, () ->
                VehicleCommand.request(COBAN_VEHICLE, CommandType.DOORS_LOCK, ADMIN.userId(), null, 2, moving(), NOW));
    }

    @Test
    void RN09_doorAndRestoreCommandsNeedAnOnlineDevice() {
        CommandException error = assertThrows(CommandException.class, () ->
                VehicleCommand.request(COBAN_VEHICLE, CommandType.DOORS_LOCK, ADMIN.userId(), null, 1, offline(), NOW));

        assertEquals("DEVICE_OFFLINE", error.code());
    }

    @Test
    void RN10_onlyTheDeviceAnswerConfirmsTheCommand() {
        VehicleCommand pending = engineStop(parked());
        assertThrows(CommandException.class, () -> pending.applyDeviceResult(true, NOW));

        VehicleCommand sent = sentEngineStop();
        assertEquals(CommandStatus.SENT, sent.status());
        assertTrue(sent.applyDeviceResult(true, NOW));
        assertEquals(CommandStatus.CONFIRMED, sent.status());
        assertEquals(NOW, sent.resultAt());
    }

    @Test
    void RN10_finalStateNeverGoesBack() {
        VehicleCommand command = sentEngineStop();
        command.applyDeviceResult(true, NOW);

        assertFalse(command.applyDeviceResult(true, NOW.plusSeconds(1)), "repeated answer");
        assertFalse(command.applyDeviceResult(false, NOW.plusSeconds(2)), "late answer");
        assertEquals(CommandStatus.CONFIRMED, command.status());
        assertEquals(NOW, command.resultAt());
        assertThrows(CommandException.class, () -> command.cancel(NOW));
    }

    @Test
    void RN10_deviceRejectionFailsTheCommand() {
        VehicleCommand command = sentEngineStop();

        command.applyDeviceResult(false, NOW);

        assertEquals(CommandStatus.FAILED, command.status());
    }

    @Test
    void RN10_canceledCommandCanNeverBeSent() {
        VehicleCommand command = engineStop(moving());

        command.cancel(NOW);

        assertEquals(CommandStatus.CANCELED, command.status());
        assertThrows(CommandException.class, () -> command.reconfirm(parked(), NOW));
        assertFalse(command.refreshSafeParking(parked(), NOW));
    }
}
