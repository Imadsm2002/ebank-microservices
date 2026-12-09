package ma.ebank.chatbot.discord;

import ma.ebank.chatbot.agent.EbankAgent;
import ma.ebank.chatbot.util.MessageSplitter;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

/**
 * Le bot répond :
 *  - à tous les messages privés (DM) ;
 *  - sur un serveur, aux messages qui le mentionnent (@bot ...) ou qui commencent par "!ebank".
 * Une conversation (mémoire) par salon Discord.
 */
public class DiscordMessageListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordMessageListener.class);
    private static final int DISCORD_MAX_LENGTH = 1900;
    private static final String COMMAND_PREFIX = "!ebank";

    private final EbankAgent agent;

    public DiscordMessageListener(EbankAgent agent) {
        this.agent = agent;
    }

    @Override
    public void onReady(ReadyEvent event) {
        log.info("Bot Discord connecté : {}", event.getJDA().getSelfUser().getName());
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }
        String content = event.getMessage().getContentRaw();
        boolean privateMessage = event.isFromType(ChannelType.PRIVATE);
        boolean mentioned = event.getMessage().getMentions().getUsers().contains(event.getJDA().getSelfUser());
        boolean command = content.startsWith(COMMAND_PREFIX);
        if (!privateMessage && !mentioned && !command) {
            return;
        }

        String question = content
                .replaceAll("<@!?\\d+>", "")
                .replaceFirst("^" + COMMAND_PREFIX, "")
                .trim();
        if (question.isEmpty()) {
            event.getChannel().sendMessage("Posez-moi une question sur les clients ou les comptes E-Bank.").queue();
            return;
        }

        String conversationId = "discord-" + event.getChannel().getId();
        event.getChannel().sendTyping().queue();

        // L'appel au LLM peut prendre quelques secondes : on ne bloque pas le thread de JDA
        CompletableFuture
                .supplyAsync(() -> agent.chat(conversationId, question))
                .exceptionally(e -> {
                    log.error("Erreur de l'agent pour Discord", e);
                    return "Désolé, une erreur est survenue : " + e.getMessage();
                })
                .thenAccept(answer -> MessageSplitter.split(answer, DISCORD_MAX_LENGTH)
                        .forEach(part -> event.getChannel().sendMessage(part).queue()));
    }
}
