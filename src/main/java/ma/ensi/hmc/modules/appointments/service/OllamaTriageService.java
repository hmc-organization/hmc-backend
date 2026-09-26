package ma.ensi.hmc.modules.appointments.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OllamaTriageService {
    
    private final AiTriageAgent aiTriageAgent;
    private final ObjectMapper objectMapper;

    public TriageResult evaluate(String symptoms, String reason, String medicalHistory, String extractedContext) {
        log.info("🧠 Starting AI Triage evaluation via LangChain4j...");

        String rawResponse = aiTriageAgent.evaluateUrgency(
                valueOrEmpty(symptoms),
                valueOrEmpty(reason),
                valueOrEmpty(medicalHistory),
                valueOrEmpty(extractedContext)
        );

        log.warn("📥 Ollama raw response: {}", rawResponse);

        try {
            // Nettoyage dyal l-JSON f 7alat l-modèle rje3 Markdown
            String cleanJson = rawResponse.replaceAll("```json", "").replaceAll("```", "").trim();
            
            JsonNode result = objectMapper.readTree(cleanJson);
            int score = result.path("urgency_score").asInt(-1);
            String priority = result.path("priority_level").asText("").toUpperCase();

            if (score < 0 || score > 100 || !isPriority(priority)) {
                throw new IllegalArgumentException("Invalid triage result: " + cleanJson);
            }
            
            return new TriageResult(score, priority, "biomistral (LangChain4j)", cleanJson);

        } catch (Exception exception) {
            log.error("❌ Failed to parse Ollama JSON response: {}", rawResponse, exception);
            // Fallback l-Manual Review ila وقع erruer
            return new TriageResult(50, "REVIEW_REQUIRED", "biomistral (Parse Error)", rawResponse);
        }
    }

    private boolean isPriority(String value) {
        return switch (value) {
            case "LOW", "MEDIUM", "HIGH", "CRITICAL", "REVIEW_REQUIRED" -> true;
            default -> false;
        };
    }

    private String valueOrEmpty(String value) {
        return value == null || value.isBlank() ? "None provided" : value.trim();
    }

    public record TriageResult(int score, String priority, String model, String rawResponse) {}
}