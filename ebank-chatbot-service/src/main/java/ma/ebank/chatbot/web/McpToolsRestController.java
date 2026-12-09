package ma.ebank.chatbot.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Test des micro-services via le client MCP, SANS passer par le LLM (aucun coût OpenAI) :
 *   GET  /tools          -> liste des outils découverts sur les serveurs MCP
 *   POST /tools/{name}   -> appelle un outil avec des arguments JSON, ex. {"id": 1}
 */
@RestController
@RequestMapping("/tools")
@Tag(name = "MCP Tools", description = "Outils MCP découverts sur customer-service et ebank-service")
public class McpToolsRestController {

    private final List<ToolCallbackProvider> providers;

    public McpToolsRestController(List<ToolCallbackProvider> providers) {
        this.providers = providers;
    }

    private List<ToolCallback> allTools() {
        return providers.stream()
                .flatMap(p -> Arrays.stream(p.getToolCallbacks()))
                .toList();
    }

    @GetMapping
    @Operation(summary = "Lister les outils MCP disponibles")
    public List<Map<String, String>> listTools() {
        return allTools().stream()
                .map(t -> Map.of(
                        "name", Objects.toString(t.getToolDefinition().name(), ""),
                        "description", Objects.toString(t.getToolDefinition().description(), ""),
                        "inputSchema", Objects.toString(t.getToolDefinition().inputSchema(), "")))
                .toList();
    }

    @PostMapping("/{name}")
    @Operation(summary = "Appeler un outil MCP (body : arguments JSON, ex. {\"id\": 1})")
    public String callTool(@PathVariable String name,
                           @RequestBody(required = false) String jsonArguments) {
        // Le client MCP peut préfixer les noms d'outils : on accepte le nom exact ou un suffixe
        ToolCallback tool = allTools().stream()
                .filter(t -> t.getToolDefinition().name().equals(name))
                .findFirst()
                .or(() -> allTools().stream()
                        .filter(t -> t.getToolDefinition().name().endsWith(name))
                        .findFirst())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Outil inconnu : " + name));
        String args = (jsonArguments == null || jsonArguments.isBlank()) ? "{}" : jsonArguments;
        return tool.call(args);
    }
}
