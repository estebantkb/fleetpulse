package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.LoadCommandPort;
import app.fleetpulse.core.commands.domain.VehicleCommand;

import java.time.Clock;

/**
 * RN-09: compares every pending engine stop with the live state of its vehicle and tells the user
 * when the reconfirmation becomes possible, or stops being possible.
 */
public class WatchSafeParkingUseCase {

    private final CommandLookup lookup;
    private final CommandJournal journal;
    private final LoadCommandPort commands;
    private final Clock clock;

    public WatchSafeParkingUseCase(CommandLookup lookup, CommandJournal journal, LoadCommandPort commands,
                                   Clock clock) {
        this.lookup = lookup;
        this.journal = journal;
        this.commands = commands;
        this.clock = clock;
    }

    /** @return how many commands changed */
    public int check() {
        int changed = 0;
        for (VehicleCommand command : commands.findAwaitingSafeParking()) {
            if (command.refreshSafeParking(lookup.liveState(command.vehicleId()), clock.instant())) {
                journal.publish(command);
                changed++;
            }
        }
        return changed;
    }
}
