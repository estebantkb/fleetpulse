package com.fleetpulse.coreapi.vehicle;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class VehicleQuery {
    private final JdbcClient jdbc;

    VehicleQuery(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<VehicleRow> findVisibleTo(String subject) {
        return jdbc.sql("""
                SELECT v.id, v.plate, v.model, v.driver_id, v.owner_id,
                       d.imei, d.type, d.ownership, d.installation_status
                FROM user_profile p
                JOIN vehicle v ON v.account_id = p.account_id
                JOIN gps_device d ON d.vehicle_id = v.id
                WHERE p.keycloak_id = :subject
                  AND (p.role = 'ACCOUNT_ADMIN'
                       OR (p.role = 'DRIVER' AND v.driver_id = p.id)
                       OR (p.role = 'VEHICLE_OWNER' AND v.owner_id = p.id))
                ORDER BY v.plate
                """).param("subject", subject).query(VehicleRow.class).list();
    }

    record VehicleRow(UUID id, String plate, String model, UUID driverId, UUID ownerId,
                      String imei, String type, String ownership, String installationStatus) {
    }
}
