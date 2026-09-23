package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class WhatsAppNotificationSender implements NotificationSender {

    @Value("${callmebot.whatsapp.apikey}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean supports(String channel) {
        return "WHATSAPP".equalsIgnoreCase(channel);
    }

    private String formatPhoneNumber(String phone) {
        if (phone.startsWith("0")) {
            return "+212" + phone.substring(1);
        }
        if (!phone.startsWith("+")) {
            return "+" + phone;
        }
        return phone;
    }

    @Override
    public void send(User user, String title, String message, String type) {
        if (user.getPhone() == null || user.getPhone().isBlank()) {
            log.warn("Cannot send WhatsApp: User {} has no phone number.", user.getId());
            return;
        }

        try {
            String formattedPhone = formatPhoneNumber(user.getPhone());
            
            String waBody = "🏥 *HMC System Alert*\n\n" +
                            "*" + title + "*\n" +
                            message + "\n\n" +
                            "_Please check your dashboard for more details._";

            // Encode the message for the URL
            String encodedMessage = URLEncoder.encode(waBody, StandardCharsets.UTF_8);

            // CallMeBot API URL
            String url = String.format("https://api.callmebot.com/whatsapp.php?phone=%s&text=%s&apikey=%s",
                    formattedPhone,
                    encodedMessage,
                    apiKey);

            // Send the request
            restTemplate.getForObject(url, String.class);
            
            log.info("💬 WHATSAPP message sent successfully to: {}", formattedPhone);
        } catch (Exception e) {
            log.error("❌ Failed to send WhatsApp to {}: {}", user.getPhone(), e.getMessage());
        }
    }
}