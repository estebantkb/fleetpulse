package app.fleetpulse.core.commands.application;

import app.fleetpulse.core.commands.application.port.LoadEngineRequestPort;
import app.fleetpulse.core.commands.domain.EngineRequest;

import java.time.Clock;

/** RN-24: a request nobody answers in 10 minutes expires. */
public class ExpireEngineRequestsUseCase {

    private final CommandJournal journal;
    private final LoadEngineRequestPort requests;
    private final Clock clock;

    public ExpireEngineRequestsUseCase(CommandJournal journal, LoadEngineRequestPort requests, Clock clock) {
        this.journal = journal;
        this.requests = requests;
        this.clock = clock;
    }

    /** @return how many requests expired */
    public int expireDue() {
        int expired = 0;
        for (EngineRequest request : requests.findWaiting()) {
            if (request.expireIfDue(clock.instant())) {
                journal.record(request, null);
                expired++;
            }
        }
        return expired;
    }
}
