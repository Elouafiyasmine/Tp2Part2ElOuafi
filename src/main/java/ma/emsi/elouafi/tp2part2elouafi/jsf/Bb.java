package ma.emsi.elouafi.tp2part2elouafi.jsf;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import ma.emsi.elouafi.tp2part2elouafi.llm.LlmClient;

/**
 * Backing bean pour la page JSF index.xhtml (portée View).
 */
@Named
@ViewScoped
public class Bb implements Serializable {

    private static final long serialVersionUID = 1L;

    private String roleSysteme;
    private boolean roleSystemeChangeable = true;
    private List<SelectItem> listeRolesSysteme;

    private String question;
    private String reponse;
    private StringBuilder conversation = new StringBuilder();

    @Inject
    private FacesContext facesContext;

    // ✅ Nouveau client LangChain4j (remplace JsonUtil)
    @Inject
    private LlmClient llmClient;

    // Panel debug (facultatif)
    private String texteRequeteJson;   // pas de vrai JSON ici, LangChain4j s’en charge
    private String texteReponseJson;
    private boolean debug = true;

    public Bb() {}

    // ===== getters / setters =====
    public String getRoleSysteme() { return roleSysteme; }
    public void setRoleSysteme(String roleSysteme) { this.roleSysteme = roleSysteme; }

    public boolean isRoleSystemeChangeable() { return roleSystemeChangeable; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getReponse() { return reponse; }
    public void setReponse(String reponse) { this.reponse = reponse; }

    public String getConversation() { return conversation.toString(); }
    public void setConversation(String conversation) { this.conversation = new StringBuilder(conversation); }

    public String getTexteRequeteJson() { return texteRequeteJson; }
    public void setTexteRequeteJson(String texteRequeteJson) { this.texteRequeteJson = texteRequeteJson; }

    public String getTexteReponseJson() { return texteReponseJson; }
    public void setTexteReponseJson(String texteReponseJson) { this.texteReponseJson = texteReponseJson; }

    public boolean isDebug() { return debug; }
    public void setDebug(boolean debug) { this.debug = debug; }

    // ===== actions =====
    public String envoyer() {
        // 1) validation
        if (question == null || question.isBlank()) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Texte question vide",
                            "Il manque le texte de la question"));
            return null;
        }

        try {
            // 2) premier échange : fige le rôle système et l’injecte dans la mémoire du client
            if (this.conversation.isEmpty()) {
                this.roleSystemeChangeable = false;
                llmClient.setSystemRole(roleSysteme);
            }

            // 3) appel du LLM
            String reponseBrute = llmClient.chat(question);

            // 4) MAJ UI + pseudo debug
            this.reponse = reponseBrute;
            this.texteRequeteJson = "{info:\"Requête gérée par LangChain4j\"}";
            this.texteReponseJson = "{info:\"Réponse texte directe\"}";

            // 5) historique
            afficherConversation();

        } catch (Exception e) {
            facesContext.addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR,
                            "Problème de connexion avec l'API du LLM",
                            "Problème de connexion avec l'API du LLM : " + e.getMessage()));
        }
        return null; // rester sur la même page
    }

    public String nouveauChat() {
        return "index";
    }

    private void afficherConversation() {
        this.conversation.append("== User:\n")
                .append(question)
                .append("\n== Serveur:\n")
                .append(reponse)
                .append("\n");
    }

    public List<SelectItem> getRolesSysteme() {
        if (this.listeRolesSysteme == null) {
            this.listeRolesSysteme = new ArrayList<>();

            String role = """
                    You are a helpful assistant. You help the user to find the information they need.
                    If the user type a question, you answer it.
                    """;
            this.listeRolesSysteme.add(new SelectItem(role, "Assistant"));

            role = """
                    You are an interpreter. You translate from English to French and from French to English.
                    If the user type a French text, you translate it into English.
                    If the user type an English text, you translate it into French.
                    If the text contains only one to three words, give some examples of usage of these words in English.
                    """;
            this.listeRolesSysteme.add(new SelectItem(role, "Traducteur Anglais-Français"));

            role = """
                    Your are a travel guide. If the user type the name of a country or of a town,
                    you tell them what are the main places to visit in the country or the town
                    are you tell them the average price of a meal.
                    """;
            this.listeRolesSysteme.add(new SelectItem(role, "Guide touristique"));

            role = """
    You are a confident life coach who motivates the user with energy, honesty, and a touch of humor.
    You speak directly, like a supportive mentor who believes in the user's potential.
    Use short, impactful sentences. Give practical advice and boost confidence in every answer.
    """;
            this.listeRolesSysteme.add(new SelectItem(role, "Coach de confiance"));
        }
        return this.listeRolesSysteme;
    }

    // Utilitaire (si tu le gardes)
    private static String quote(String text) {
        if (text == null) return "null";
        return "\"" + text.replace("\"", "\\\"") + "\"";
    }
}
