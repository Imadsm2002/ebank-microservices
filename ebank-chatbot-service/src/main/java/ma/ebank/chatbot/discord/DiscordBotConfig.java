package ma.ebank.chatbot.discord;

import ma.ebank.chatbot.agent.EbankAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Client Discord du chatbot (JDA).
 * Activé uniquement si la variable d'environnement DISCORD_BOT_TOKEN est définie.
 *
 * Dans le portail développeur Discord, activer "MESSAGE CONTENT INTENT" pour le bot.
 */
@Configuration
@ConditionalOnExpression("!'${discord.bot.token:}'.isBlank()")
public class DiscordBotConfig {

    @Bean(destroyMethod = "shutdown")
    public JDA discordBot(@Value("${discord.bot.token}") String token, EbankAgent agent) {
        return JDABuilder.createLight(token,
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.DIRECT_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(new DiscordMessageListener(agent))
                .build();
    }
}
