package com.fleetpulse.coreapi.commands.domain;

import org.junit.jupiter.api.Test;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.FOREIGN_ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.OTHER_DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.OWNER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.PHONE_ONLY_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.TRUSTED_DRIVER;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandPolicyTest {

    @Test
    void RN05_adminOwnerAndTrustedDriverCanCommandTheVehicle() {
        assertDoesNotThrow(() -> CommandPolicy.checkCanCommand(ADMIN, COBAN_VEHICLE));
        assertDoesNotThrow(() -> CommandPolicy.checkCanCommand(OWNER, COBAN_VEHICLE));
        assertDoesNotThrow(() -> CommandPolicy.checkCanCommand(TRUSTED_DRIVER, COBAN_VEHICLE));
    }

    @Test
    void RN05_driverOfAnotherVehicleCannotCommandIt() {
        CommandException error = assertThrows(CommandException.class,
                () -> CommandPolicy.checkCanCommand(OTHER_DRIVER, COBAN_VEHICLE));

        assertEquals(CommandException.Kind.FORBIDDEN, error.kind());
    }

    @Test
    void RN05_vehicleOfAnotherAccountIsNotFound() {
        CommandException error = assertThrows(CommandException.class,
                () -> CommandPolicy.checkCanView(FOREIGN_ADMIN, COBAN_VEHICLE));

        assertEquals(CommandException.Kind.NOT_FOUND, error.kind());
    }

    @Test
    void RN23_phoneOnlyVehicleCannotReceiveCommands() {
        CommandException error = assertThrows(CommandException.class,
                () -> CommandPolicy.checkCanCommand(ADMIN, PHONE_ONLY_VEHICLE));

        assertEquals("PHONE_ONLY_VEHICLE", error.code());
        assertEquals(CommandException.Kind.UNPROCESSABLE, error.kind());
    }

    @Test
    void RN24_driverWithoutPermissionMustSendARequest() {
        CommandException error = assertThrows(CommandException.class,
                () -> CommandPolicy.checkCanCommand(DRIVER, COBAN_VEHICLE));

        assertEquals("NO_DIRECT_PERMISSION", error.code());
        assertDoesNotThrow(() -> CommandPolicy.checkCanRequestStop(DRIVER, COBAN_VEHICLE));
    }

    @Test
    void RN24_onlyAdminOrOwnerAnswersARequest() {
        assertDoesNotThrow(() -> CommandPolicy.checkCanAnswerRequest(ADMIN, COBAN_VEHICLE));
        assertDoesNotThrow(() -> CommandPolicy.checkCanAnswerRequest(OWNER, COBAN_VEHICLE));
        assertThrows(CommandException.class, () -> CommandPolicy.checkCanAnswerRequest(TRUSTED_DRIVER, COBAN_VEHICLE));
    }
}
