package com.fleetpulse.coreapi.adapters.out.persistence;

import com.fleetpulse.coreapi.application.port.out.UserDirectoryPort;
import com.fleetpulse.coreapi.domain.user.ManagedRole;
import com.fleetpulse.coreapi.domain.user.ManagedUser;
import com.fleetpulse.coreapi.domain.user.NewUser;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcUserDirectoryAdapter implements UserDirectoryPort {
    private final JdbcClient jdbc;

    public JdbcUserDirectoryAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean emailExists(String email) {
        return jdbc.sql("SELECT COUNT(*) FROM user_profile WHERE email = :email")
                .param("email", email).query(Integer.class).single() > 0;
    }

    @Override
    public boolean vehiclesBelongTo(List<UUID> vehicleIds, UUID accountId) {
        if (vehicleIds.isEmpty()) {
            return true;
        }
        int found = jdbc.sql("SELECT COUNT(*) FROM vehicle WHERE account_id = :accountId AND id IN (:ids)")
                .param("accountId", accountId).param("ids", vehicleIds).query(Integer.class).single();
        return found == new HashSet<>(vehicleIds).size();
    }

    @Override
    @Transactional
    public ManagedUser save(UUID accountId, String keycloakId, NewUser user) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO user_profile (id, account_id, keycloak_id, role, name, email, can_stop_engine)
                VALUES (:id, :accountId, :keycloakId, :role, :name, :email, :canStopEngine)
                """)
                .param("id", id).param("accountId", accountId).param("keycloakId", keycloakId)
                .param("role", user.role().name()).param("name", user.name()).param("email", user.email())
                .param("canStopEngine", user.canStopEngine())
                .update();
        assignVehicles(id, accountId, user.role(), user.vehicleIds());
        return new ManagedUser(id, user.name(), user.email(), user.role(), user.canStopEngine(), user.vehicleIds());
    }

    /** A driver goes to {@code vehicle.driver_id}, a vehicle owner to {@code vehicle.owner_id}. */
    private void assignVehicles(UUID userId, UUID accountId, ManagedRole role, List<UUID> vehicleIds) {
        if (vehicleIds.isEmpty()) {
            return;
        }
        String column = role == ManagedRole.DRIVER ? "driver_id" : "owner_id";
        jdbc.sql("UPDATE vehicle SET " + column + " = :userId WHERE account_id = :accountId AND id IN (:ids)")
                .param("userId", userId).param("accountId", accountId).param("ids", vehicleIds)
                .update();
    }
}
