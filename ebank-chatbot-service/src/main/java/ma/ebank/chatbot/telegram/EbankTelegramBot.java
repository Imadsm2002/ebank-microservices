package ma.ebank.chatbot.telegram;

import ma.ebank.chatbot.agent.EbankAgent;
import ma.ebank.chatbot.util.MessageSplitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.BotSession;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.AfterBotRegistration;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/**
 * Client Telegram du chatbot (long polling : aucune URL publique nécessaire).
 * Activé uniquement si la variable d'environnement TELEGRAM_BOT_TOKEN est définie.
 * Une conversation (mémoire) par chat Telegram.
 */
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isBlank()")
public class EbankTelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private static final Logger log = LoggerFactory.getLogger(EbankTelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4000;

    private final String token;
    private final TelegramClient telegramClient;
    private final EbankAgent agent;

    public EbankTelegramBot(@Value("${telegram.bot.token}") String token, EbankAgent agent) {
        this.token = token;
        this.telegramClient = new OkHttpTelegramClient(token);
        this.agent = agent;
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        Long chatId = update.getMessage().getChatId();
        String text = update.getMessage().getText().trim();

        String answer;
        if (text.startsWith("/start")) {
            answer = "Bonjour ! Je suis l'assistant E-Bank. Posez-moi une question, par exemple :\n"
                    + "- Quels sont les clients de la banque ?\n"
                    + "- Quels sont les comptes de Hassan et leurs soldes ?";
        } else {
            try {
                answer = agent.chat("telegram-" + chatId, text);
            } catch (Exception e) {
                log.error("Erreur de l'agent pour le chat Telegram {}", chatId, e);
                answer = "Désolé, une erreur est survenue : " + e.getMessage();
            }
        }

        for (String part : MessageSplitter.split(answer, TELEGRAM_MAX_LENGTH)) {
            try {
                telegramClient.execute(SendMessage.builder()
                        .chatId(String.valueOf(chatId))
                        .text(part)
                        .build());
            } catch (TelegramApiException e) {
                log.error("Impossible d'envoyer la réponse Telegram", e);
            }
        }
    }

    @AfterBotRegistration
    public void afterRegistration(BotSession botSession) {
        log.info("Bot Telegram enregistré, session active : {}", botSession.isRunning());
    }
}
