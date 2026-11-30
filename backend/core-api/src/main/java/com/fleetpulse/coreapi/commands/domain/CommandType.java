package com.fleetpulse.coreapi.commands.domain;

/** Commands a Coban device can execute (table {@code vehicle_command}). */
public enum CommandType {

    ENGINE_STOP(2, true),
    ENGINE_RESTORE(1, false),
    DOORS_LOCK(1, false),
    DOORS_UNLOCK(1, false);

    private final int requiredConfirmations;
    private final boolean reasonRequired;

    CommandType(int requiredConfirmations, boolean reasonRequired) {
        this.requiredConfirmations = requiredConfirmations;
        this.reasonRequired = reasonRequired;
    }

    public int requiredConfirmations() {
        return requiredConfirmations;
    }

    public boolean reasonRequired() {
        return reasonRequired;
    }

    /** Only the engine stop waits for the safe parked state and a reconfirmation (RN-09). */
    public boolean waitsForSafeParking() {
        return this == ENGINE_STOP;
    }
}
