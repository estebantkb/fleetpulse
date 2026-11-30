package com.fleetpulse.coreapi.commands.domain;

import org.junit.jupiter.api.Test;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.NOW;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.REASON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineRequestTest {

    private static EngineRequest openRequest() {
        return EngineRequest.open(COBAN_VEHICLE, DRIVER.userId(), REASON, NOW);
    }

    @Test
    void RN24_requestNeedsAReason() {
        assertThrows(CommandException.class, () -> EngineRequest.open(COBAN_VEHICLE, DRIVER.userId(), "", NOW));
    }

    @Test
    void RN24_approvalNeedsTwoConfirmations() {
        EngineRequest request = openRequest();

        assertThrows(CommandException.class, () -> request.approve(ADMIN.userId(), 1, NOW));
        assertEquals(EngineRequest.Status.WAITING, request.status());

        request.approve(ADMIN.userId(), 2, NOW);
        assertEquals(EngineRequest.Status.APPROVED, request.status());
        assertEquals(ADMIN.userId(), request.answeredBy());
    }

    @Test
    void RN24_requestExpiresAfterTenMinutes() {
        EngineRequest request = openRequest();

        assertFalse(request.expireIfDue(NOW.plus(EngineRequest.TIME_TO_ANSWER).minusSeconds(1)));
        assertTrue(request.expireIfDue(NOW.plus(EngineRequest.TIME_TO_ANSWER)));
        assertEquals(EngineRequest.Status.EXPIRED, request.status());
    }

    @Test
    void RN24_dueRequestCannotBeApprovedEvenBeforeTheSweep() {
        EngineRequest request = openRequest();

        assertThrows(CommandException.class,
                () -> request.approve(ADMIN.userId(), 2, NOW.plus(EngineRequest.TIME_TO_ANSWER)));
    }

    @Test
    void RN24_answeredRequestCannotBeAnsweredAgain() {
        EngineRequest request = openRequest();
        request.reject(ADMIN.userId(), NOW);

        assertThrows(CommandException.class, () -> request.approve(ADMIN.userId(), 2, NOW));
        assertFalse(request.expireIfDue(NOW.plus(EngineRequest.TIME_TO_ANSWER)));
        assertEquals(EngineRequest.Status.REJECTED, request.status());
    }
}
