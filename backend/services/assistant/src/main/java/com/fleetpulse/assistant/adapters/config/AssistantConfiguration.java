package com.fleetpulse.assistant.adapters.config;

import com.fleetpulse.assistant.adapters.out.context.StubFleetContextAdapter;
import com.fleetpulse.assistant.adapters.out.llm.SpringAiChatModelAdapter;
import com.fleetpulse.assistant.adapters.out.memory.InMemoryConversationMemoryAdapter;
import com.fleetpulse.assistant.application.port.out.ChatModelPort;
import com.fleetpulse.assistant.application.port.out.ChatModelUnavailableException;
import com.fleetpulse.assistant.application.usecase.AskAssistantUseCase;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class AssistantConfiguration {

    /**
     * Spring AI creates the OpenAI-compatible {@link ChatModel} only with
     * {@code ASSISTANT_LLM_PROVIDER=openai}. Without it the service still starts (tests, local) and
     * every question answers 503.
     */
    @Bean
    ChatModelPort chatModelPort(ObjectProvider<ChatModel> chatModel) {
        ChatModel model = chatModel.getIfAvailable();
        if (model == null) {
            return messages -> {
                throw new ChatModelUnavailableException();
            };
        }
        return new SpringAiChatModelAdapter(ChatClient.create(model));
    }

    @Bean
    AskAssistantUseCase askAssistantUseCase(ChatModelPort chatModel,
                                            @Value("${fleetpulse.assistant.max-turns}") int maxTurns,
                                            @Value("${fleetpulse.assistant.max-conversations}") int maxConversations) {
        return new AskAssistantUseCase(chatModel, new StubFleetContextAdapter(),
                new InMemoryConversationMemoryAdapter(maxTurns, maxConversations));
    }
}
