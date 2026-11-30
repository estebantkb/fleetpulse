package com.fleetpulse.coreapi.commands.application.port;

/** Immutable audit log of commands and requests (RN-10; DynamoDB in FTW-86 and FTW-96). Append only. */
public interface AppendAuditEventPort {

    void append(AuditEvent event);
}
