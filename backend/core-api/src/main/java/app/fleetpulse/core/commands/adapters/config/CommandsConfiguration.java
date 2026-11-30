package app.fleetpulse.core.commands.adapters.config;

import app.fleetpulse.core.commands.adapters.persistence.InMemoryAuditLog;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryCommandStore;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryEngineRequestStore;
import app.fleetpulse.core.commands.adapters.persistence.InMemoryFleetDirectory;
import app.fleetpulse.core.commands.application.AnswerEngineRequestUseCase;
import app.fleetpulse.core.commands.application.CancelCommandUseCase;
import app.fleetpulse.core.commands.application.CommandJournal;
import app.fleetpulse.core.commands.application.CommandLookup;
import app.fleetpulse.core.commands.application.ExpireEngineRequestsUseCase;
import app.fleetpulse.core.commands.application.ListCommandsUseCase;
import app.fleetpulse.core.commands.application.ListEngineRequestsUseCase;
import app.fleetpulse.core.commands.application.ReconfirmCommandUseCase;
import app.fleetpulse.core.commands.application.RecordDeviceResultUseCase;
import app.fleetpulse.core.commands.application.RequestEngineStopUseCase;
import app.fleetpulse.core.commands.application.SendCommandUseCase;
import app.fleetpulse.core.commands.application.WatchSafeParkingUseCase;
import app.fleetpulse.core.commands.application.port.PublishCommandEventPort;
import app.fleetpulse.core.commands.application.port.SendToDevicePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Wires the commands module (dependency inversion, ADR-029). The application layer has no Spring
 * annotations; only this class knows which adapter implements each port. Replacing an in-memory
 * adapter (PostgreSQL in FTW-43, DynamoDB audit in FTW-86 and FTW-96) only changes a bean here.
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
    CommandLookup commandLookup(InMemoryFleetDirectory directory, InMemoryCommandStore commands,
                                InMemoryEngineRequestStore requests) {
        return new CommandLookup(directory, directory, directory, commands, requests);
    }

    @Bean
    CommandJournal commandJournal(InMemoryCommandStore commands, InMemoryEngineRequestStore requests,
                                  InMemoryAuditLog audit, PublishCommandEventPort events, Clock commandsClock) {
        return new CommandJournal(commands, requests, audit, events, commandsClock);
    }

    @Bean
    SendCommandUseCase sendCommandUseCase(CommandLookup lookup, CommandJournal journal, SendToDevicePort device,
                                          Clock commandsClock) {
        return new SendCommandUseCase(lookup, journal, device, commandsClock);
    }

    @Bean
    ReconfirmCommandUseCase reconfirmCommandUseCase(CommandLookup lookup, CommandJournal journal,
                                                    SendToDevicePort device, Clock commandsClock) {
        return new ReconfirmCommandUseCase(lookup, journal, device, commandsClock);
    }

    @Bean
    CancelCommandUseCase cancelCommandUseCase(CommandLookup lookup, CommandJournal journal, Clock commandsClock) {
        return new CancelCommandUseCase(lookup, journal, commandsClock);
    }

    @Bean
    RecordDeviceResultUseCase recordDeviceResultUseCase(CommandLookup lookup, CommandJournal journal,
                                                        Clock commandsClock) {
        return new RecordDeviceResultUseCase(lookup, journal, commandsClock);
    }

    @Bean
    WatchSafeParkingUseCase watchSafeParkingUseCase(CommandLookup lookup, CommandJournal journal,
                                                    InMemoryCommandStore commands, Clock commandsClock) {
        return new WatchSafeParkingUseCase(lookup, journal, commands, commandsClock);
    }

    @Bean
    ListCommandsUseCase listCommandsUseCase(CommandLookup lookup, InMemoryCommandStore commands) {
        return new ListCommandsUseCase(lookup, commands);
    }

    @Bean
    RequestEngineStopUseCase requestEngineStopUseCase(CommandLookup lookup, CommandJournal journal,
                                                      Clock commandsClock) {
        return new RequestEngineStopUseCase(lookup, journal, commandsClock);
    }

    @Bean
    AnswerEngineRequestUseCase answerEngineRequestUseCase(CommandLookup lookup, CommandJournal journal,
                                                          Clock commandsClock) {
        return new AnswerEngineRequestUseCase(lookup, journal, commandsClock);
    }

    @Bean
    ExpireEngineRequestsUseCase expireEngineRequestsUseCase(CommandJournal journal,
                                                            InMemoryEngineRequestStore requests,
                                                            Clock commandsClock) {
        return new ExpireEngineRequestsUseCase(journal, requests, commandsClock);
    }

    @Bean
    ListEngineRequestsUseCase listEngineRequestsUseCase(CommandLookup lookup, InMemoryEngineRequestStore requests) {
        return new ListEngineRequestsUseCase(lookup, requests);
    }
}
