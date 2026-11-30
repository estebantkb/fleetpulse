package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.adapters.web.CommandDtos.ApiError;
import com.fleetpulse.coreapi.commands.domain.CommandException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps the errors of the commands module to the status codes and error format of 4.6. */
@RestControllerAdvice(basePackageClasses = CommandErrorHandler.class)
class CommandErrorHandler {

    @ExceptionHandler(CommandException.class)
    ResponseEntity<ApiError> rule(CommandException e) {
        HttpStatus status = switch (e.kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNPROCESSABLE -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
        return ResponseEntity.status(status).body(new ApiError(e.code(), e.getMessage(), null));
    }

    @ExceptionHandler({CurrentUser.UnauthenticatedException.class, MissingRequestHeaderException.class})
    ResponseEntity<ApiError> unauthenticated() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError("UNAUTHENTICATED", "A valid bearer token is required", null));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable() {
        return ResponseEntity.badRequest()
                .body(new ApiError("INVALID_BODY", "The request body is missing or malformed", null));
    }
}
