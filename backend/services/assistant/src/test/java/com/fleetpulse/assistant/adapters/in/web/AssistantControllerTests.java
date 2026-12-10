package com.fleetpulse.assistant.adapters.in.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fleetpulse.assistant.application.port.out.ChatModelPort;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/** The real security chain and use case; only the LLM is replaced. */
@SpringBootTest
@AutoConfigureMockMvc
class AssistantControllerTests {
    private static final String BODY = "{\"question\":\"How many vehicles are online?\"}";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ChatModelPort chatModel;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().jwt(token -> token.subject("admin-a"))
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_ACCOUNT_ADMIN")));
    }

    @Test
    void accountAdminGetsAnAnswerAndAConversationId() throws Exception {
        when(chatModel.complete(anyList())).thenReturn("Two vehicles are online.");

        mvc.perform(post(AssistantController.PATH).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Two vehicles are online."))
                .andExpect(jsonPath("$.conversationId").isNotEmpty());
    }

    @Test
    void aProviderFailureIsAServiceUnavailableError() throws Exception {
        when(chatModel.complete(anyList())).thenThrow(
                new com.fleetpulse.assistant.application.port.out.ChatModelUnavailableException(
                        new IllegalStateException("429 Too Many Requests")));

        mvc.perform(post(AssistantController.PATH).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ASSISTANT_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("The language model did not answer"));
    }

    @Test
    void rejectsAnOversizedConversationId() throws Exception {
        mvc.perform(post(AssistantController.PATH).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"hi\",\"conversationId\":\"" + "c".repeat(65) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresAToken() throws Exception {
        mvc.perform(post(AssistantController.PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void otherRolesAreForbidden() throws Exception {
        mvc.perform(post(AssistantController.PATH)
                        .with(jwt().authorities(List.of(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsAnEmptyOrTooLongQuestion() throws Exception {
        mvc.perform(post(AssistantController.PATH).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"question\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mvc.perform(post(AssistantController.PATH).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
