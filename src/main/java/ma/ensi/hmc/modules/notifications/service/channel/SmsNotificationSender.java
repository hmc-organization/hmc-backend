package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.extern.slf4j.Slf4j;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Service
public class SmsNotificationSender implements NotificationSender {

    @Value("${vonage.api-key}")
    private String apiKey;

    @Value("${vonage.api-secret}")
    private String apiSecret;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supports(String channel) {
        return "SMS".equalsIgnoreCase(channel);
    }

    private String formatPhoneNumber(String phone) {
        // Vonage k-y-tleb r-raqm hta hwa bla "+"
        String formatted = phone.replace("+", "");
        if (formatted.startsWith("0")) {
            return "212" + formatted.substring(1);
        }
        return formatted;
    }

    @Override
    public void send(User user, String title, String message, String type) {
        if (user.getPhone() == null || user.getPhone().isBlank()) {
            return;
        }
        if (apiKey.isBlank() || apiSecret.isBlank()) {
            log.warn("Skipping SMS notification because Vonage credentials are not configured.");
            return;
        }

        try {
            String formattedPhone = formatPhoneNumber(user.getPhone());
            String smsBody = "HMC Alert [" + type + "]: " + title;

            String url = "https://rest.nexmo.com/sms/json";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Body Payload lli k-t-9bel Vonage
            Map<String, String> body = Map.of(
                    "api_key", apiKey,
                    "api_secret", apiSecret,
                    "to", formattedPhone,
                    "from", "VonageAPIs",
                    "text", smsBody
            );

            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            String responseBody = restTemplate.postForObject(url, request, String.class);
            JsonNode response = objectMapper.readTree(responseBody);
            JsonNode smsResponse = response.path("messages").path(0);

            if (!"0".equals(smsResponse.path("status").asText())) {
                log.error("Vonage rejected SMS to {}: {} ({})",
                        formattedPhone,
                        smsResponse.path("error-text").asText("Unknown provider error"),
                        smsResponse.path("status").asText("Unknown status"));
                return;
            }

            log.info("📱 SMS (Vonage) sent successfully to: {}", formattedPhone);

        } catch (Exception e) {
            log.error("❌ SMS Vonage Failed to {}: {}", user.getPhone(), e.getMessage());
        }
    }
}