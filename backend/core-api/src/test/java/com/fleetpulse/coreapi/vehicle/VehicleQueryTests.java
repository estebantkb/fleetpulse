package com.fleetpulse.coreapi.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

class VehicleQueryTests {
    private EmbeddedDatabase database;
    private VehicleQuery query;

    @BeforeEach
    void setUp() {
        database = new EmbeddedDatabaseBuilder().generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2).build();
        JdbcClient jdbc = JdbcClient.create(database);
        seedVehicles(jdbc);
        query = new VehicleQuery(jdbc);
    }

    static void seedVehicles(JdbcClient jdbc) {
        jdbc.sql("CREATE TABLE user_profile (id UUID, account_id INT, keycloak_id VARCHAR, role VARCHAR)").update();
        jdbc.sql("""
                CREATE TABLE vehicle (id UUID, account_id INT, plate VARCHAR, model VARCHAR,
                                      driver_id UUID, owner_id UUID)
                """).update();
        jdbc.sql("""
                CREATE TABLE gps_device (vehicle_id UUID, imei VARCHAR, type VARCHAR,
                                         ownership VARCHAR, installation_status VARCHAR)
                """).update();

        UUID admin = UUID.randomUUID();
        UUID driver = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        insertProfile(jdbc, admin, "admin-a", "ACCOUNT_ADMIN");
        insertProfile(jdbc, driver, "driver-a", "DRIVER");
        insertProfile(jdbc, owner, "owner-a", "VEHICLE_OWNER");
        insertVehicle(jdbc, 1, "A-001", driver, owner);
        insertVehicle(jdbc, 1, "A-002", null, null);
        insertVehicle(jdbc, 2, "B-001", driver, owner);
    }

    @AfterEach
    void closeDatabase() {
        database.shutdown();
    }

    @Test
    void adminOnlySeesVehiclesInTheirAccount() {
        assertThat(query.findVisibleTo("admin-a")).extracting(VehicleQuery.VehicleRow::plate)
                .containsExactly("A-001", "A-002");
    }

    @Test
    void driverAndOwnerOnlySeeAssignedVehiclesInTheirAccount() {
        assertThat(query.findVisibleTo("driver-a")).extracting(VehicleQuery.VehicleRow::plate)
                .containsExactly("A-001");
        assertThat(query.findVisibleTo("owner-a")).extracting(VehicleQuery.VehicleRow::plate)
                .containsExactly("A-001");
    }

    @Test
    void unknownSubjectSeesNoVehicles() {
        assertThat(query.findVisibleTo("unknown")).isEmpty();
    }

    private static void insertProfile(JdbcClient jdbc, UUID id, String subject, String role) {
        jdbc.sql("INSERT INTO user_profile VALUES (?, 1, ?, ?)")
                .param(id).param(subject).param(role).update();
    }

    private static void insertVehicle(JdbcClient jdbc, int account, String plate, UUID driver, UUID owner) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO vehicle VALUES (?, ?, ?, 'Demo', ?, ?)")
                .param(id).param(account).param(plate).param(driver).param(owner).update();
        jdbc.sql("INSERT INTO gps_device VALUES (?, ?, 'PHONE', 'BOUGHT', 'INSTALLED')")
                .param(id).param(plate).update();
    }
}
