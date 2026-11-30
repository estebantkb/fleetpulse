package com.fleetpulse.coreapi.commands.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Aggregate root of an engine stop request from a driver without the direct permission (RN-24).
 * The admin or the owner approves it with two confirmations or rejects it; after 10 minutes
 * without an answer it expires.
 */
public final class EngineRequest {

    public static final Duration TIME_TO_ANSWER = Duration.ofMinutes(10);
    private static final int APPROVAL_CONFIRMATIONS = 2;

    public enum Status { WAITING, APPROVED, REJECTED, EXPIRED }

    private final UUID id;
    private final UUID vehicleId;
    private final UUID accountId;
    private final UUID requestedBy;
    private final Reason reason;
    private final Instant createdAt;
    private Status status;
    private UUID answeredBy;
    private Instant answeredAt;

    private EngineRequest(CommandTarget target, UUID requestedBy, Reason reason, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.vehicleId = target.vehicleId();
        this.accountId = target.accountId();
        this.requestedBy = requestedBy;
        this.reason = reason;
        this.createdAt = createdAt;
        this.status = Status.WAITING;
    }

    /** Opens a request. Permissions are checked before, with {@link CommandPolicy#checkCanRequestStop}. */
    public static EngineRequest open(CommandTarget target, UUID driverId, String reason, Instant now) {
        return new EngineRequest(target, driverId, new Reason(reason), now);
    }

    public void approve(UUID approverId, int confirmations, Instant now) {
        checkWaiting(now);
        if (confirmations != APPROVAL_CONFIRMATIONS) {
            throw CommandException.invalid("CONFIRMATIONS_REQUIRED", "The approval needs two confirmations");
        }
        answer(Status.APPROVED, approverId, now);
    }

    public void reject(UUID approverId, Instant now) {
        checkWaiting(now);
        answer(Status.REJECTED, approverId, now);
    }

    /** @return true when the request changed to EXPIRED */
    public boolean expireIfDue(Instant now) {
        if (status != Status.WAITING || now.isBefore(expiresAt())) {
            return false;
        }
        status = Status.EXPIRED;
        answeredAt = now;
        return true;
    }

    public Instant expiresAt() {
        return createdAt.plus(TIME_TO_ANSWER);
    }

    private void checkWaiting(Instant now) {
        if (status != Status.WAITING || !now.isBefore(expiresAt())) {
            throw CommandException.conflict("REQUEST_NOT_WAITING", "The request was already answered or expired");
        }
    }

    private void answer(Status newStatus, UUID approverId, Instant now) {
        status = newStatus;
        answeredBy = approverId;
        answeredAt = now;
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

    public UUID requestedBy() {
        return requestedBy;
    }

    public Reason reason() {
        return reason;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Status status() {
        return status;
    }

    public UUID answeredBy() {
        return answeredBy;
    }

    public Instant answeredAt() {
        return answeredAt;
    }
}
