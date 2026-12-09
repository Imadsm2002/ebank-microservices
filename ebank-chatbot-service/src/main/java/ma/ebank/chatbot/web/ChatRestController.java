package ma.ebank.chatbot.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import ma.ebank.chatbot.agent.EbankAgent;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Client REST du chatbot.
 *   GET  /chat?query=...&conversationId=...   -> réponse en texte brut
 *   POST /chat  {"message": "...", "conversationId": "..."}  -> {"conversationId": "...", "answer": "..."}
 */
@RestController
@RequestMapping("/chat")
@Tag(name = "Chat", description = "Discuter avec l'agent IA de la banque")
public class ChatRestController {

    private final EbankAgent agent;

    public ChatRestController(EbankAgent agent) {
        this.agent = agent;
    }

    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    @Operation(summary = "Poser une question à l'agent (réponse en texte)")
    public String chat(@RequestParam String query,
                       @RequestParam(defaultValue = "rest-default") String conversationId) {
        return agent.chat(conversationId, query);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Poser une question à l'agent (JSON)")
    public ChatAnswer chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "message is required");
        }
        String conversationId = request.conversationId() == null || request.conversationId().isBlank()
                ? "rest-default" : request.conversationId();
        return new ChatAnswer(conversationId, agent.chat(conversationId, request.message()));
    }

    public record ChatRequest(String message, String conversationId) {
    }

    public record ChatAnswer(String conversationId, String answer) {
    }
}
