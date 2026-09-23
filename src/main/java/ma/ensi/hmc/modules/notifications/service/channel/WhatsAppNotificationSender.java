package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.extern.slf4j.Slf4j;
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
public class WhatsAppNotificationSender implements NotificationSender {

    @Value("${meta.whatsapp.token}")
    private String token;

    @Value("${meta.whatsapp.phone-id}")
    private String phoneId;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean supports(String channel) {
        return "WHATSAPP".equalsIgnoreCase(channel);
    }

    private String formatPhoneNumber(String phone) {
        // Meta WhatsApp k-y-tleb r-raqm bla "+" (mitalan: 212600000000)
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

        try {
            String formattedPhone = formatPhoneNumber(user.getPhone());
            String waBody = "🏥 *HMC System Alert*\n\n*" + title + "*\n" + message;

            String url = "https://graph.facebook.com/v18.0/" + phoneId + "/messages";

            // Headers
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Body Payload lli k-t-9bel Meta
            Map<String, Object> body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", formattedPhone,
                    "type", "text",
                    "text", Map.of("body", waBody)
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForObject(url, request, String.class);
            
            log.info("💬 WHATSAPP (Meta) sent successfully to: {}", formattedPhone);

        } catch (Exception e) {
            log.error("❌ WHATSAPP Meta Failed to {}: {}", user.getPhone(), e.getMessage());
        }
    }
}