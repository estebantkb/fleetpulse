package com.fleetpulse.coreapi.commands.application;

import com.fleetpulse.coreapi.commands.application.port.AuditEvent;
import com.fleetpulse.coreapi.commands.domain.CommandException;
import com.fleetpulse.coreapi.commands.domain.CommandStatus;
import com.fleetpulse.coreapi.commands.domain.CommandType;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.PHONE_ONLY_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.REASON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VehicleCommandServiceTest {

    private final CommandTestBed bed = new CommandTestBed();
    private final UUID vehicle = COBAN_VEHICLE.vehicleId();

    private VehicleCommand stop() {
        return bed.commands.send(ADMIN.userId(), vehicle, CommandType.ENGINE_STOP, REASON, 2);
    }

    @Test
    void RN09_engineStopWaitsForSafeParkingAndReconfirmationBeforeReachingTheDevice() {
        bed.vehicleIs(bed.movingNow());
        VehicleCommand command = stop();

        assertEquals(CommandStatus.PENDING, command.status());
        assertEquals(0, bed.commands.refreshSafeParking(), "still moving");
        assertThrows(CommandException.class, () -> bed.commands.reconfirm(ADMIN.userId(), vehicle, command.id()));
        assertTrue(bed.sentToDevice.isEmpty());

        bed.clock.advance(Duration.ofMinutes(1));
        bed.vehicleIs(bed.parkedNow());
        assertEquals(1, bed.commands.refreshSafeParking());
        assertTrue(command.reconfirmationRequired());
        assertEquals(command.id(), bed.published.getLast(), "the app is told to ask for the reconfirmation");

        bed.commands.reconfirm(ADMIN.userId(), vehicle, command.id());
        assertEquals(CommandStatus.SENT, command.status());
        assertEquals(List.of(command.id()), bed.sentToDevice);

        bed.commands.applyDeviceResult(command.id(), true);
        assertEquals(CommandStatus.CONFIRMED, command.status());
    }

    @Test
    void RN09_invalidStopIsRefusedAndNothingIsSaved() {
        bed.vehicleIs(bed.parkedNow());

        assertThrows(CommandException.class,
                () -> bed.commands.send(ADMIN.userId(), vehicle, CommandType.ENGINE_STOP, null, 2));
        assertThrows(CommandException.class,
                () -> bed.commands.send(ADMIN.userId(), vehicle, CommandType.ENGINE_STOP, REASON, 1));

        assertTrue(bed.commands.list(ADMIN.userId(), vehicle).isEmpty());
        assertTrue(bed.audit.events().isEmpty());
    }

    @Test
    void RN10_everyTransitionIsAuditedAndRepeatedAnswersAreIgnored() {
        bed.vehicleIs(bed.parkedNow());
        VehicleCommand command = stop();
        bed.commands.reconfirm(ADMIN.userId(), vehicle, command.id());
        bed.commands.applyDeviceResult(command.id(), true);

        bed.commands.applyDeviceResult(command.id(), true);
        bed.commands.applyDeviceResult(command.id(), false);

        List<String> actions = bed.audit.events().stream().map(AuditEvent::action).toList();
        assertEquals(List.of("ENGINE_STOP:PENDING", "ENGINE_STOP:SENT", "ENGINE_STOP:CONFIRMED"), actions);
        AuditEvent first = bed.audit.events().getFirst();
        assertEquals(ADMIN.userId(), first.userId());
        assertEquals(REASON, first.reason());
        assertEquals(0.0, first.speedKmh());
        assertEquals(CommandStatus.CONFIRMED, command.status());
    }

    @Test
    void RN10_canceledStopIsNeverSent() {
        bed.vehicleIs(bed.movingNow());
        VehicleCommand command = stop();

        bed.commands.cancel(ADMIN.userId(), vehicle, command.id());
        bed.vehicleIs(bed.parkedNow());

        assertEquals(0, bed.commands.refreshSafeParking());
        assertThrows(CommandException.class, () -> bed.commands.reconfirm(ADMIN.userId(), vehicle, command.id()));
        assertTrue(bed.sentToDevice.isEmpty());
    }

    @Test
    void RN09_doorCommandGoesToTheDeviceAtOnce() {
        bed.vehicleIs(bed.movingNow());

        VehicleCommand command = bed.commands.send(ADMIN.userId(), vehicle, CommandType.DOORS_LOCK, null, 1);

        assertEquals(CommandStatus.SENT, command.status());
        assertEquals(List.of(command.id()), bed.sentToDevice);
    }

    @Test
    void RN23_phoneOnlyVehicleIsRefused() {
        CommandException error = assertThrows(CommandException.class, () -> bed.commands.send(
                ADMIN.userId(), PHONE_ONLY_VEHICLE.vehicleId(), CommandType.DOORS_LOCK, null, 1));

        assertEquals("PHONE_ONLY_VEHICLE", error.code());
    }

    @Test
    void RN05_driverWithoutPermissionCannotSendOrCancel() {
        bed.vehicleIs(bed.movingNow());
        VehicleCommand command = stop();

        assertThrows(CommandException.class,
                () -> bed.commands.send(DRIVER.userId(), vehicle, CommandType.ENGINE_STOP, REASON, 2));
        assertThrows(CommandException.class, () -> bed.commands.cancel(DRIVER.userId(), vehicle, command.id()));
        assertEquals(1, bed.commands.list(DRIVER.userId(), vehicle).size(), "the driver still sees the history");
    }
}
