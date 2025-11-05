package ma.emsi.elouafi.tp2part2elouafi.llm;

import jakarta.enterprise.context.Dependent;
import java.io.Serializable;
import java.time.Duration;

import dev.langchain4j.memory.ChatMemory;                     // ✅ bon import
import dev.langchain4j.memory.chat.MessageWindowChatMemory;   // ✅ mémoire fenêtre
import dev.langchain4j.data.message.SystemMessage;            // ✅ pour SystemMessage.from(...)
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;

/**
 * Client métier LangChain4j pour dialoguer avec Gemini.
 * Portée CDI: @Dependent (détruit avec le backing bean).
 */
@Dependent
public class LlmClient implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Interface du service IA (une méthode suffit) */
    public interface Assistant {
        String chat(String prompt);
    }

    private transient ChatModel model;
    private transient ChatMemory chatMemory;
    private transient Assistant assistant;

    private String systemRole;

    public LlmClient() {
        // Clé API
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) apiKey = System.getenv("GEMINI_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Variable d'environnement GEMINI_API_KEY (ou GEMINI_KEY) manquante.");
        }

        // Modèle Gemini
        this.model = GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName("gemini-2.5-flash")         // ✅ modèle demandé
                .temperature(0.3)
                .responseFormat(ResponseFormat.TEXT)
                .timeout(Duration.ofSeconds(90))
                .logRequestsAndResponses(false)
                .build();

        // Mémoire + assistant
        rebuildAssistant(false);
    }

    /** Définit le rôle système, réinitialise la mémoire et le précharge en SystemMessage. */
    public void setSystemRole(String systemRole) {
        this.systemRole = (systemRole == null) ? "" : systemRole.trim();
        rebuildAssistant(true);
    }

    /** Envoie un prompt au LLM et renvoie la réponse texte. */
    public String chat(String prompt) {
        if (prompt == null || prompt.isBlank()) return "La question est vide.";
        ensureReady();
        return assistant.chat(prompt);
    }

    // ===== internes =====
    private void rebuildAssistant(boolean keepSystemMsg) {
        // fenêtre des 10 derniers messages (les SystemMessage ne sont pas évincés)
        this.chatMemory = MessageWindowChatMemory.withMaxMessages(10);

        if (keepSystemMsg && systemRole != null && !systemRole.isBlank()) {
            this.chatMemory.add(SystemMessage.from(systemRole));
        }

        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(this.model)
                .chatMemory(this.chatMemory)
                .build();
    }

    private void ensureReady() {
        if (this.assistant == null) rebuildAssistant(true);
    }
}
