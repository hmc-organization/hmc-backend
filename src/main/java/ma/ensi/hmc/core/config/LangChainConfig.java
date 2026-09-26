
package ma.ensi.hmc.core.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.service.AiServices;
import ma.ensi.hmc.modules.appointments.service.AiTriageAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class LangChainConfig {

    @Value("${app.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${app.ollama.model:biomistral}")
    private String ollamaModel;

    @Value("${app.ollama.timeout-minutes:5}")
    private int timeoutMinutes;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OllamaChatModel.builder()
                .baseUrl(ollamaBaseUrl)
                .modelName(ollamaModel)
                .temperature(0.0) // 0.0 bash y-koun strict w y-3ti ghir l-factuel
                .format("json") // Forcer Ollama y-red JSON s7i7
                .timeout(Duration.ofMinutes(timeoutMinutes))
                .build();
    }

    @Bean
    public AiTriageAgent aiTriageAgent(ChatLanguageModel chatLanguageModel) {
        return AiServices.builder(AiTriageAgent.class)
                .chatLanguageModel(chatLanguageModel)
                .build();
    }
}