package org.example.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import org.example.ebankbot.agents.EbankAIAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class TelegramBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4000; // hard limit is 4096

    @Value("${telegram.token}")
    private String telegramBotToken;

    private final EbankAIAgent aiAgent;

    public TelegramBot(EbankAIAgent aiAgent) {
        this.aiAgent = aiAgent;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegramRequest) {
        if (!telegramRequest.hasMessage()) return;

        Message message = telegramRequest.getMessage();
        long chatId = message.getChatId();

        try {
            String messageText = message.getText();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;

            if (message.hasPhoto()) {
                caption = message.getCaption();
                if (caption == null) caption = "What do you see in this image?";

                // Telegram sends several sizes of the same photo: keep the largest (the last one)
                List<PhotoSize> photos = message.getPhoto();
                PhotoSize ps = photos.get(photos.size() - 1);

                GetFile getFile = new GetFile();
                getFile.setFileId(ps.getFileId());
                File file = execute(getFile);

                // Download the bytes ourselves: the file URL contains the bot token
                // and must never be given to OpenAI.
                byte[] bytes;
                try (InputStream in = downloadFileAsStream(file)) {
                    bytes = in.readAllBytes();
                }

                mediaList.add(Media.builder()
                        .mimeType(MimeTypeUtils.IMAGE_JPEG)
                        .data(new ByteArrayResource(bytes))
                        .build());
            }

            String query = messageText != null ? messageText : caption;
            if (query == null) return; // neither text nor photo (sticker, voice...)

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();

            sendTypingQuestion(chatId);
            String answer = aiAgent.chat("telegram-" + chatId, new Prompt(userMessage));
            sendTextMessage(chatId, answer == null || answer.isBlank() ? "..." : answer);

        } catch (Exception e) {
            log.error("Failed to handle Telegram update for chat {}", chatId, e);
            try {
                sendTextMessage(chatId, "Sorry, something went wrong while processing your message.");
            } catch (TelegramApiException ignored) {
                // nothing more to do
            }
        }
    }

    @Override
    public String getBotUsername() {
        return "MundiaAIBot"; // must be the username you chose in BotFather
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        for (int start = 0; start < text.length(); start += TELEGRAM_MAX_LENGTH) {
            String part = text.substring(start, Math.min(text.length(), start + TELEGRAM_MAX_LENGTH));
            execute(new SendMessage(String.valueOf(chatId), part));
        }
    }

    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}