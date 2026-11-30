package com.fleetpulse.coreapi.commands.domain;

/** Why a user asks for an engine stop (RN-09). Trimmed, 3 to 300 characters. */
public record Reason(String value) {

    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 300;

    public Reason {
        if (value == null || value.isBlank()) {
            throw CommandException.invalid("REASON_REQUIRED", "A reason is required");
        }
        value = value.strip();
        if (value.length() < MIN_LENGTH || value.length() > MAX_LENGTH) {
            throw CommandException.invalid("REASON_LENGTH",
                    "The reason must have between " + MIN_LENGTH + " and " + MAX_LENGTH + " characters");
        }
    }

    /** A reason when the text is present, or null for commands where it is optional. */
    static Reason optional(String value) {
        return value == null || value.isBlank() ? null : new Reason(value);
    }
}
