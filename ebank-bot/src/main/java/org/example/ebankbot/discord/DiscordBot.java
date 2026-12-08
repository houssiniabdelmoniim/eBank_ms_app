package org.example.ebankbot.discord;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.example.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;

@DiscordController
public class DiscordBot {
    private static final int DISCORD_MAX_LENGTH = 1900; // hard limit is 2000

    private final EbankAIAgent ebankAIAgent;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    private void perform(MessageReceivedEvent event){
        if (event.getAuthor().isBot()) return;
        String query = event.getMessage().getContentRaw();
        if (query.isBlank()) return;

        String response = ebankAIAgent.chat("discord-" + event.getChannel().getId(), new Prompt(query));
        if (response == null || response.isBlank()) response = "...";

        for (int start = 0; start < response.length(); start += DISCORD_MAX_LENGTH) {
            String part = response.substring(start, Math.min(response.length(), start + DISCORD_MAX_LENGTH));
            event.getChannel().sendMessage(part).queue();
        }
    }
}