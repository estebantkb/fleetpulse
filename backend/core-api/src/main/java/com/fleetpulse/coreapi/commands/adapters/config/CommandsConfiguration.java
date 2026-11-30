package com.fleetpulse.coreapi.commands.adapters.config;

import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryAuditLog;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryCommandStore;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryEngineRequestStore;
import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryFleetDirectory;
import com.fleetpulse.coreapi.commands.application.CommandContext;
import com.fleetpulse.coreapi.commands.application.EngineRequestService;
import com.fleetpulse.coreapi.commands.application.VehicleCommandService;
import com.fleetpulse.coreapi.commands.application.port.PublishCommandEventPort;
import com.fleetpulse.coreapi.commands.application.port.SendToDevicePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Wires the commands module. The application layer has no Spring annotations; only this class
 * knows which adapter implements each port. Replacing an in-memory adapter (PostgreSQL in FTW-43,
 * DynamoDB audit in FTW-86 and FTW-96) only changes a bean here.
 */
@Configuration
@EnableScheduling
class CommandsConfiguration {

    @Bean
    Clock commandsClock() {
        return Clock.systemUTC();
    }

    @Bean
    InMemoryFleetDirectory fleetDirectory() {
        return new InMemoryFleetDirectory();
    }

    @Bean
    InMemoryCommandStore commandStore() {
        return new InMemoryCommandStore();
    }

    @Bean
    InMemoryEngineRequestStore engineRequestStore() {
        return new InMemoryEngineRequestStore();
    }

    @Bean
    InMemoryAuditLog auditLog() {
        return new InMemoryAuditLog();
    }

    @Bean
    CommandContext commandContext(InMemoryFleetDirectory directory, InMemoryCommandStore commands,
                                  InMemoryEngineRequestStore requests, InMemoryAuditLog audit,
                                  PublishCommandEventPort events, Clock commandsClock) {
        return new CommandContext(directory, directory, directory, commands, requests, audit, events, commandsClock);
    }

    @Bean
    VehicleCommandService vehicleCommandService(CommandContext context, InMemoryCommandStore commands,
                                                SendToDevicePort device) {
        return new VehicleCommandService(context, commands, device);
    }

    @Bean
    EngineRequestService engineRequestService(CommandContext context, InMemoryEngineRequestStore requests,
                                              VehicleCommandService commands) {
        return new EngineRequestService(context, requests, commands);
    }
}
