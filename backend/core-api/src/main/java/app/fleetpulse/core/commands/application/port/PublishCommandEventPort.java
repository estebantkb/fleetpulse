package app.fleetpulse.core.commands.application.port;

import app.fleetpulse.core.commands.domain.EngineRequest;
import app.fleetpulse.core.commands.domain.VehicleCommand;

/** Live updates for the apps: {@code vehicle.{id}.commands} and {@code account.{id}.engine-requests} (4.7). */
public interface PublishCommandEventPort {

    void commandChanged(VehicleCommand command);

    void engineRequestChanged(EngineRequest request);
}
