package com.fleetpulse.coreapi.application.usecase;

import static com.fleetpulse.coreapi.application.usecase.UserManagementRejected.Reason.EMAIL_TAKEN;
import static com.fleetpulse.coreapi.application.usecase.UserManagementRejected.Reason.ENGINE_PERMISSION_NOT_ALLOWED;
import static com.fleetpulse.coreapi.application.usecase.UserManagementRejected.Reason.NO_ACCOUNT;
import static com.fleetpulse.coreapi.application.usecase.UserManagementRejected.Reason.PLAN_NOT_ALLOWED;
import static com.fleetpulse.coreapi.application.usecase.UserManagementRejected.Reason.UNKNOWN_VEHICLE;

import com.fleetpulse.coreapi.application.port.out.AccountPort;
import com.fleetpulse.coreapi.application.port.out.IdentityProviderPort;
import com.fleetpulse.coreapi.application.port.out.UserDirectoryPort;
import com.fleetpulse.coreapi.domain.account.Account;
import com.fleetpulse.coreapi.domain.user.ManagedUser;
import com.fleetpulse.coreapi.domain.user.NewUser;
import com.fleetpulse.coreapi.domain.user.TemporaryPassword;

/**
 * Drivers and vehicle owners of the account of the admin (FTW-117, US-04). The account comes from
 * the admin, never from the request.
 */
public class ManageUsersUseCase {
    private final AccountPort accounts;
    private final IdentityProviderPort identity;
    private final UserDirectoryPort directory;

    public ManageUsersUseCase(AccountPort accounts, IdentityProviderPort identity, UserDirectoryPort directory) {
        this.accounts = accounts;
        this.identity = identity;
        this.directory = directory;
    }

    /** The new user and the temporary password, which is shown only once. */
    public record CreatedUser(ManagedUser user, String temporaryPassword) {
    }

    public CreatedUser create(String adminSubject, NewUser user) {
        Account account = accountManagingUsers(adminSubject);
        if (!user.hasValidEnginePermission()) {
            throw new UserManagementRejected(ENGINE_PERMISSION_NOT_ALLOWED);
        }
        if (!directory.vehiclesBelongTo(user.vehicleIds(), account.id())) {
            throw new UserManagementRejected(UNKNOWN_VEHICLE);
        }
        if (directory.emailExists(user.email())) {
            throw new UserManagementRejected(EMAIL_TAKEN);
        }
        String password = TemporaryPassword.generate();
        String keycloakId = identity.createUser(user.name(), user.email(), user.role(), password);
        try {
            return new CreatedUser(directory.save(account.id(), keycloakId, user), password);
        } catch (RuntimeException e) {
            try {
                identity.deleteUser(keycloakId);
            } catch (RuntimeException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw e;
        }
    }

    private Account accountManagingUsers(String adminSubject) {
        Account account = accounts.findBySubject(adminSubject)
                .orElseThrow(() -> new UserManagementRejected(NO_ACCOUNT));
        if (!account.plan().allowsUserManagement()) {
            throw new UserManagementRejected(PLAN_NOT_ALLOWED);
        }
        return account;
    }
}
