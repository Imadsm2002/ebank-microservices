package ma.ebank.chatbot.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Agent IA de la banque.
 *
 *  - LLM : OpenAI (Spring AI ChatClient)
 *  - Outils : ceux exposés en MCP par customer-service (:8081/mcp) et ebank-service (:8082/mcp),
 *    fournis automatiquement par le starter client MCP sous forme de ToolCallbackProvider
 *  - Mémoire : une conversation par conversationId (REST, chat Telegram, salon Discord)
 */
@Service
public class EbankAgent {

    private static final Logger log = LoggerFactory.getLogger(EbankAgent.class);

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel de la banque E-Bank.
            Tu aides les conseillers à consulter les clients et leurs comptes bancaires.

            Règles :
            - Utilise TOUJOURS les outils disponibles pour obtenir les données ; n'invente jamais
              un client, un compte ou un solde.
            - Si une information est introuvable, dis-le clairement.
            - Pour retrouver un client par son nom, utilise la recherche par nom, puis son id
              pour consulter ses comptes.
            - Avant de créer un client ou un compte, vérifie que tu as toutes les informations
              nécessaires ; sinon, demande-les.
            - Présente les montants avec leur devise (ex. 12 500,00 MAD).
            - Réponds dans la langue de l'utilisateur, de façon concise et structurée.
            """;

    private final ChatClient chatClient;

    public EbankAgent(ChatClient.Builder builder,
                      List<ToolCallbackProvider> mcpToolProviders,
                      ChatMemory chatMemory) {
        mcpToolProviders.forEach(p -> {
            for (var tool : p.getToolCallbacks()) {
                log.info("Outil MCP disponible pour l'agent : {}", tool.getToolDefinition().name());
            }
        });
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(mcpToolProviders.toArray(new ToolCallbackProvider[0]))
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * Pose une question à l'agent.
     *
     * @param conversationId identifiant de la conversation (garde l'historique des échanges)
     * @param question       message de l'utilisateur
     */
    public String chat(String conversationId, String question) {
        log.info("[{}] question : {}", conversationId, question);
        String answer = chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
        log.info("[{}] réponse : {}", conversationId, answer);
        return answer;
    }
}
