package com.fleetpulse.coreapi.commands.application.port;

import com.fleetpulse.coreapi.commands.domain.EngineRequest;
import com.fleetpulse.coreapi.commands.domain.VehicleCommand;

/** Live updates for the apps: {@code vehicle.{id}.commands} and {@code account.{id}.engine-requests} (4.7). */
public interface PublishCommandEventPort {

    void commandChanged(VehicleCommand command);

    void engineRequestChanged(EngineRequest request);
}
