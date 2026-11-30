package com.fleetpulse.coreapi.commands.adapters.web;

import com.fleetpulse.coreapi.commands.adapters.memory.InMemoryFleetDirectory;
import com.fleetpulse.coreapi.commands.domain.LiveState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.ADMIN;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.COBAN_VEHICLE;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.DRIVER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.OWNER;
import static com.fleetpulse.coreapi.commands.domain.DomainFixtures.PHONE_ONLY_VEHICLE;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP contract of 4.6: status codes, the error format and the engine stop flow end to end. */
@SpringBootTest
@AutoConfigureMockMvc
class CommandApiTest {

    private static final String STOP = """
            {"type": "ENGINE_STOP", "reason": "Vehicle reported stolen", "confirmations": 2}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private InMemoryFleetDirectory directory;

    @BeforeEach
    void seed() {
        directory.putActor(ADMIN);
        directory.putActor(OWNER);
        directory.putActor(DRIVER);
        directory.putTarget(COBAN_VEHICLE);
        directory.putTarget(PHONE_ONLY_VEHICLE);
        vehicleSpeed(60);
    }

    @Test
    void RN09_stopWithoutReasonAnswers400WithTheErrorFormat() throws Exception {
        sendCommand(ADMIN.userId(), COBAN_VEHICLE.vehicleId(), """
                {"type": "ENGINE_STOP", "confirmations": 2}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void callWithoutTokenAnswers401() throws Exception {
        mvc.perform(post("/api/v1/vehicles/{id}/commands", COBAN_VEHICLE.vehicleId())
                        .contentType(MediaType.APPLICATION_JSON).content(STOP))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void RN23_phoneOnlyVehicleAnswers422() throws Exception {
        sendCommand(ADMIN.userId(), PHONE_ONLY_VEHICLE.vehicleId(), STOP)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PHONE_ONLY_VEHICLE"));
    }

    @Test
    void RN24_driverWithoutPermissionAnswers403() throws Exception {
        sendCommand(DRIVER.userId(), COBAN_VEHICLE.vehicleId(), STOP)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NO_DIRECT_PERMISSION"));
    }

    @Test
    void RN09_engineStopFlowFromRequestToDeviceConfirmation() throws Exception {
        UUID vehicle = COBAN_VEHICLE.vehicleId();
        String body = sendCommand(ADMIN.userId(), vehicle, STOP)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.speedAtRequest").value(60.0))
                .andReturn().getResponse().getContentAsString();
        String commandId = json.readTree(body).path("id").asString();
        String commandPath = "/api/v1/vehicles/" + vehicle + "/commands/" + commandId;

        mvc.perform(post(commandPath + "/reconfirm").header(HttpHeaders.AUTHORIZATION, token(ADMIN.userId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_SAFELY_PARKED"));

        vehicleSpeed(0);
        mvc.perform(post(commandPath + "/reconfirm").header(HttpHeaders.AUTHORIZATION, token(ADMIN.userId())))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("SENT"));

        for (int answer = 0; answer < 2; answer++) {
            mvc.perform(post("/internal/v1/commands/{id}/device-result", commandId)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"accepted\": true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CONFIRMED"));
        }
    }

    @Test
    void RN24_driverRequestIsApprovedByTheOwner() throws Exception {
        String body = mvc.perform(post("/api/v1/vehicles/{id}/engine-requests", COBAN_VEHICLE.vehicleId())
                        .header(HttpHeaders.AUTHORIZATION, token(DRIVER.userId()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"Armed robbery\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andReturn().getResponse().getContentAsString();
        String requestId = json.readTree(body).path("id").asString();

        mvc.perform(post("/api/v1/engine-requests/{id}/approve", requestId)
                        .header(HttpHeaders.AUTHORIZATION, token(OWNER.userId()))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"confirmations\": 2}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.engineRequestId").value(requestId));
    }

    private ResultActions sendCommand(UUID userId, UUID vehicleId, String body) throws Exception {
        return mvc.perform(post("/api/v1/vehicles/{id}/commands", vehicleId)
                .header(HttpHeaders.AUTHORIZATION, token(userId))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void vehicleSpeed(double speedKmh) {
        directory.putLiveState(COBAN_VEHICLE.vehicleId(), new LiveState(true, Instant.now(), speedKmh));
    }

    /** Token as the API gateway forwards it; the signature is checked there, not here. */
    private static String token(UUID userId) {
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        String payload = base64.encodeToString(("{\"sub\":\"" + userId + "\"}").getBytes(StandardCharsets.UTF_8));
        return "Bearer e30." + payload + ".signature";
    }
}
