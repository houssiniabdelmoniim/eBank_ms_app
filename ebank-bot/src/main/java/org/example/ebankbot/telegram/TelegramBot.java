package org.example.ebankbot.telegram;


import jakarta.annotation.PostConstruct;
import lombok.Value;
import org.example.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.UrlResource;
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

import javax.print.attribute.standard.Media;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import static jdk.internal.agent.Agent.getText;

@Component
public class TelegramBot extends TelegramLongPollingBot {
    @Value("${telegram.token}")
    private String telegramBotToken;
    private EbankAIAgent aiAgent;

    public TelegramBot(EbankAIAgent aiAgent){
        this.aiAgent = aiAgent;
    }
    @PostConstruct
    public void registerTelegramBot(){
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegramRequest) {
        try {
            if (!telegramRequest.hasMessage()) return;

            Message message = telegramRequest.getMessage();
            Long chatId = message.getChatId();
            String messageText = message.getText();
            List<PhotoSize> photos = message.getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption = null;

            if (photos != null && !photos.isEmpty()) {
                caption = message.getCaption();
                if (caption == null) caption = "What do you see in this image";

                // Telegram envoie plusieurs tailles de la même photo : on prend la plus grande (la dernière)
                PhotoSize ps = photos.get(photos.size() - 1);
                String fileId = ps.getFileId();

                GetFile getFile = new GetFile();
                getFile.setFileId(fileId);
                File file = execute(getFile);

                String filePath = file.getFilePath();
                String textUrl = "https://api.telegram.org/file/bot" + getBotToken() + "/" + filePath;
                URL fileUrl = new URL(textUrl);

                mediaList.add(Media.builder()
                        .id(fileId)
                        .mimeType(MimeTypeUtils.IMAGE_JPEG)
                        .data(new UrlResource(fileUrl))
                        .build());
            }

            String query = messageText != null ? messageText : caption;
            if (query == null) return; // ni texte ni photo (sticker, etc.)

            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media((org.springframework.ai.content.Media) mediaList)
                    .build();

            sendTypingQuestion(chatId);
            String answer = aiAgent.chat(new Prompt(userMessage));
            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getBotUsername() {
        return "MundiaAIBot";
    }
    @Override
    public String getBotToken() { return telegramBotToken; }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }

    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }

}
