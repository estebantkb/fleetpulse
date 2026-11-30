package com.fleetpulse.coreapi.commands.domain;

/**
 * A business rule of the commands module was not met. The {@link Kind} tells the web adapter
 * which HTTP status to answer; the code is the stable value of the error format of 4.6.
 */
public class CommandException extends RuntimeException {

    public enum Kind { INVALID, FORBIDDEN, NOT_FOUND, CONFLICT, UNPROCESSABLE }

    private final Kind kind;
    private final String code;

    private CommandException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public static CommandException invalid(String code, String message) {
        return new CommandException(Kind.INVALID, code, message);
    }

    public static CommandException forbidden(String code, String message) {
        return new CommandException(Kind.FORBIDDEN, code, message);
    }

    public static CommandException notFound(String code, String message) {
        return new CommandException(Kind.NOT_FOUND, code, message);
    }

    public static CommandException conflict(String code, String message) {
        return new CommandException(Kind.CONFLICT, code, message);
    }

    public static CommandException unprocessable(String code, String message) {
        return new CommandException(Kind.UNPROCESSABLE, code, message);
    }

    public Kind kind() {
        return kind;
    }

    public String code() {
        return code;
    }
}
