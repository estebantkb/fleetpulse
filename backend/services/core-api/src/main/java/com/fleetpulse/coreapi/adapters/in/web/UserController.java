package com.fleetpulse.coreapi.adapters.in.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fleetpulse.coreapi.application.usecase.ManageUsersUseCase;
import com.fleetpulse.coreapi.application.usecase.UserManagementRejected;
import com.fleetpulse.coreapi.domain.user.ManagedRole;
import com.fleetpulse.coreapi.domain.user.ManagedUser;
import com.fleetpulse.coreapi.domain.user.NewUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/v1/users} of the contract: drivers and vehicle owners of the account (FTW-117). */
@RestController
class UserController {
    static final String PATH = "/api/v1/users";

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final ManageUsersUseCase users;

    UserController(ManageUsersUseCase users) {
        this.users = users;
    }

    @PostMapping(PATH)
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse create(@AuthenticationPrincipal Jwt token, @Valid @RequestBody UserRequest body) {
        ManagedRole role = ManagedRole.from(body.role()).orElseThrow(() -> new RoleNotAllowed(body.role()));
        ManageUsersUseCase.CreatedUser created = users.create(token.getSubject(), body.toNewUser(role));
        log.info("User created admin={} user={} role={}", token.getSubject(), created.user().id(), role);
        return UserResponse.of(created.user(), created.temporaryPassword());
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> roleNotAllowed(RoleNotAllowed rejection) {
        return ResponseEntity.badRequest().body(
                new ErrorResponse("ROLE_NOT_ALLOWED", "Only DRIVER and VEHICLE_OWNER users can be created"));
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> rejected(UserManagementRejected rejection, Principal admin) {
        log.info("User operation rejected admin={} reason={}", admin.getName(), rejection.reason());
        String code = rejection.reason().name();
        return switch (rejection.reason()) {
            case NO_ACCOUNT -> error(HttpStatus.FORBIDDEN, code, "Your user has no account");
            case PLAN_NOT_ALLOWED -> error(HttpStatus.FORBIDDEN, code, "The Personal plan has no other users");
            case ENGINE_PERMISSION_NOT_ALLOWED -> error(HttpStatus.BAD_REQUEST, code,
                    "Only a driver can get the engine stop permission");
            case UNKNOWN_VEHICLE -> error(HttpStatus.BAD_REQUEST, code, "A vehicle is not in this account");
            case EMAIL_TAKEN -> error(HttpStatus.CONFLICT, code, "The email is already used");
        };
    }

    private static ResponseEntity<ErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message));
    }

    /** A role the admin may not give; checked here because it is a field of the request. */
    static class RoleNotAllowed extends RuntimeException {
        RoleNotAllowed(String role) {
            super(role);
        }
    }

    /** {@code UserInput} of the contract. */
    record UserRequest(@NotBlank @Size(max = 150) String name,
                       @NotBlank @Email @Size(max = 255) String email,
                       @NotNull String role,
                       boolean canStopEngine,
                       List<@NotNull UUID> vehicleIds) {

        NewUser toNewUser(ManagedRole managedRole) {
            return new NewUser(name, email, managedRole, canStopEngine, vehicleIds == null ? List.of() : vehicleIds);
        }
    }

    /** {@code User} of the contract; {@code temporaryPassword} only when it was just set. */
    record UserResponse(UUID id, String name, String email, String role, boolean canStopEngine,
                        List<UUID> vehicleIds,
                        @JsonInclude(JsonInclude.Include.NON_NULL) String temporaryPassword) {

        static UserResponse of(ManagedUser user, String temporaryPassword) {
            return new UserResponse(user.id(), user.name(), user.email(), user.role().name(), user.canStopEngine(),
                    user.vehicleIds(), temporaryPassword);
        }
    }
}
