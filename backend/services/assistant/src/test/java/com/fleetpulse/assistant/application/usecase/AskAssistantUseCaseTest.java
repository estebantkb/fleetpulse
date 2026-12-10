package com.fleetpulse.assistant.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fleetpulse.assistant.adapters.out.memory.InMemoryConversationMemoryAdapter;
import com.fleetpulse.assistant.domain.assistant.AssistantAnswer;
import com.fleetpulse.assistant.domain.assistant.ChatMessage;
import com.fleetpulse.assistant.domain.assistant.ChatMessage.Role;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AskAssistantUseCaseTest {
    private final List<List<ChatMessage>> prompts = new ArrayList<>();
    private final AskAssistantUseCase useCase = new AskAssistantUseCase(
            messages -> {
                prompts.add(messages);
                return "answer " + prompts.size();
            },
            subject -> "vehicles of " + subject,
            new InMemoryConversationMemoryAdapter(10, 100));

    @Test
    void systemPromptCarriesTheContextOfTheTokenSubjectAndTheQuestionComesLast() {
        AssistantAnswer answer = useCase.execute("admin-a", "Where is A-001?", null);

        List<ChatMessage> prompt = prompts.get(0);
        assertThat(prompt.get(0).role()).isEqualTo(Role.SYSTEM);
        assertThat(prompt.get(0).text()).contains("vehicles of admin-a").contains("don't know");
        assertThat(prompt.get(prompt.size() - 1)).isEqualTo(new ChatMessage(Role.USER, "Where is A-001?"));
        assertThat(answer.answer()).isEqualTo("answer 1");
        assertThat(answer.conversationId()).isNotBlank();
    }

    @Test
    void aFollowUpReplaysThePreviousTurn() {
        String id = useCase.execute("admin-a", "first", null).conversationId();

        useCase.execute("admin-a", "second", id);

        assertThat(prompts.get(1)).extracting(ChatMessage::text)
                .containsSubsequence("first", "answer 1", "second");
    }

    @Test
    void anotherUserCannotReadAConversationByItsId() {
        String id = useCase.execute("admin-a", "secret question", null).conversationId();

        useCase.execute("admin-b", "hello", id);

        assertThat(prompts.get(1)).extracting(ChatMessage::text).doesNotContain("secret question");
    }
}
