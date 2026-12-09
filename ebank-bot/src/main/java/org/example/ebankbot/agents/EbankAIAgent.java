package org.example.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class EbankAIAgent {
    private final ChatClient chatClient;
    public static final String DEFAULT_CONVERSATION_ID = "default";

    public EbankAIAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory, ToolCallbackProvider tools){
        this.chatClient = chatClient
                .defaultSystem("""
                        Vous un assistant qui se charge de répondre aux questions
                        de l'utilisateur à propos des clients et des comptes bancaires, en fonction du contexte fourni.
                        Si aucun contexte n'est fourni, répond avec JE NE SAIS PAS
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    /** One memory per conversation, e.g. "telegram-123456" or "discord-987654". */
    public String chat(String conversationId, Prompt prompt){
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    /** Used by the REST controller (/chat): shared default conversation. */
    public String chat(Prompt prompt){
        return chat(DEFAULT_CONVERSATION_ID, prompt);
    }
}