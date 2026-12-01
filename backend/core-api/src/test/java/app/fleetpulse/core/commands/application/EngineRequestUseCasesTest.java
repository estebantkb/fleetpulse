package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.domain.CommandException;
import app.fleetpulse.core.commands.domain.CommandStatus;
import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.VehicleCommand;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static app.fleetpulse.core.commands.domain.DomainFixtures.ADMIN;
import static app.fleetpulse.core.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static app.fleetpulse.core.commands.domain.DomainFixtures.DRIVER;
import static app.fleetpulse.core.commands.domain.DomainFixtures.OWNER;
import static app.fleetpulse.core.commands.domain.DomainFixtures.REASON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineRequestUseCasesTest {

    private final CommandTestBed bed = new CommandTestBed();
    private final UUID vehicle = COBAN_VEHICLE.vehicleId();

    @Test
    void RN24_approvedRequestCreatesAPendingStopReconfirmedByTheApprover() {
        bed.vehicleIs(bed.movingNow());
        EngineRequest request = bed.requestStop.request(DRIVER.userId(), vehicle, REASON);
        assertEquals(List.of(request), bed.listRequests.listWaiting(OWNER.userId()));
        assertTrue(bed.listRequests.listWaiting(DRIVER.userId()).isEmpty());

        VehicleCommand command = bed.answer.approve(OWNER.userId(), request.id(), 2);

        assertEquals(EngineRequest.Status.APPROVED, request.status());
        assertEquals(CommandStatus.PENDING, command.status());
        assertEquals(OWNER.userId(), command.userId());
        assertEquals(request.id(), command.engineRequestId());
        assertEquals(REASON, command.reason().value());

        bed.vehicleIs(bed.parkedNow());
        bed.reconfirm.reconfirm(OWNER.userId(), vehicle, command.id());
        assertEquals(CommandStatus.SENT, command.status());
    }

    @Test
    void RN24_approvalWithOneConfirmationIsRefused() {
        EngineRequest request = bed.requestStop.request(DRIVER.userId(), vehicle, REASON);

        assertThrows(CommandException.class, () -> bed.answer.approve(ADMIN.userId(), request.id(), 1));
        assertEquals(EngineRequest.Status.WAITING, request.status());
    }

    @Test
    void RN24_driverCannotApproveTheirOwnRequest() {
        EngineRequest request = bed.requestStop.request(DRIVER.userId(), vehicle, REASON);

        assertThrows(CommandException.class, () -> bed.answer.approve(DRIVER.userId(), request.id(), 2));
    }

    @Test
    void RN24_unansweredRequestExpiresAfterTenMinutes() {
        EngineRequest request = bed.requestStop.request(DRIVER.userId(), vehicle, REASON);

        bed.clock.advance(EngineRequest.TIME_TO_ANSWER);
        assertEquals(1, bed.expire.expireDue());

        assertEquals(EngineRequest.Status.EXPIRED, request.status());
        assertThrows(CommandException.class, () -> bed.answer.approve(ADMIN.userId(), request.id(), 2));
        assertEquals("ENGINE_REQUEST:EXPIRED", bed.audit.events().getLast().action());
    }

    @Test
    void RN24_rejectedRequestCreatesNoCommand() {
        EngineRequest request = bed.requestStop.request(DRIVER.userId(), vehicle, REASON);

        bed.answer.reject(ADMIN.userId(), request.id());

        assertEquals(EngineRequest.Status.REJECTED, request.status());
        assertTrue(bed.listCommands.list(ADMIN.userId(), vehicle).isEmpty());
    }
}
