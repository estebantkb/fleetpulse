package com.fleetpulse.coreapi.commands.domain;

/** Life cycle of a command. PENDING and SENT are open; the others are final (RN-10). */
public enum CommandStatus {

    PENDING,
    SENT,
    CONFIRMED,
    REJECTED,
    FAILED,
    CANCELED;

    public boolean isFinal() {
        return this != PENDING && this != SENT;
    }
}
