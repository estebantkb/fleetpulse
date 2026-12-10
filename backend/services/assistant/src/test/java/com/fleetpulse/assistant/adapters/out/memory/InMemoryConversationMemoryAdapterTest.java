package com.fleetpulse.assistant.adapters.out.memory;

import static org.assertj.core.api.Assertions.assertThat;

import com.fleetpulse.assistant.domain.assistant.ChatMessage;
import com.fleetpulse.assistant.domain.assistant.ChatMessage.Role;
import org.junit.jupiter.api.Test;

class InMemoryConversationMemoryAdapterTest {

    private static void turn(InMemoryConversationMemoryAdapter memory, String id, String text) {
        memory.append(id, new ChatMessage(Role.USER, text), new ChatMessage(Role.ASSISTANT, "re " + text));
    }

    @Test
    void keepsOnlyTheLastTurnsOfAConversation() {
        InMemoryConversationMemoryAdapter memory = new InMemoryConversationMemoryAdapter(2, 10);
        turn(memory, "c", "1");
        turn(memory, "c", "2");
        turn(memory, "c", "3");

        assertThat(memory.history("c")).extracting(ChatMessage::text).containsExactly("2", "re 2", "3", "re 3");
    }

    @Test
    void dropsTheOldestConversationWhenFull() {
        InMemoryConversationMemoryAdapter memory = new InMemoryConversationMemoryAdapter(2, 2);
        turn(memory, "a", "1");
        turn(memory, "b", "1");
        turn(memory, "c", "1");

        assertThat(memory.history("a")).isEmpty();
        assertThat(memory.history("c")).hasSize(2);
    }

    @Test
    void anActiveConversationSurvivesNewerOnes() {
        InMemoryConversationMemoryAdapter memory = new InMemoryConversationMemoryAdapter(2, 2);
        turn(memory, "a", "1");
        turn(memory, "b", "1");
        memory.history("a");
        turn(memory, "c", "1");

        assertThat(memory.history("a")).hasSize(2);
        assertThat(memory.history("b")).isEmpty();
    }
}
