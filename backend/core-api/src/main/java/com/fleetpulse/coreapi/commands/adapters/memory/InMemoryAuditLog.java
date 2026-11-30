package com.fleetpulse.coreapi.commands.adapters.memory;

import com.fleetpulse.coreapi.commands.application.port.AppendAuditEventPort;
import com.fleetpulse.coreapi.commands.application.port.AuditEvent;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Append-only audit log kept in memory until the DynamoDB adapter exists (FTW-86, FTW-96).
 * It has no update or delete operation, as RN-10 requires.
 */
public class InMemoryAuditLog implements AppendAuditEventPort {

    private final List<AuditEvent> events = new CopyOnWriteArrayList<>();

    @Override
    public void append(AuditEvent event) {
        events.add(event);
    }

    /** Read-only copy, oldest first. */
    public List<AuditEvent> events() {
        return List.copyOf(events);
    }
}
