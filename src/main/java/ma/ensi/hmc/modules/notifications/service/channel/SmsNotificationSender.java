package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SmsNotificationSender implements NotificationSender {

    @Override
    public boolean supports(String channel) {
        return "SMS".equalsIgnoreCase(channel);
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
            log.warn("Cannot send SMS: User {} has no phone number.", user.getId());
            return;
        }

        try {
            String formattedPhone = formatPhoneNumber(user.getPhone());
            String smsBody = "HMC Alert [" + type + "]: " + title + " - " + message;

            // SIMULATION: Log it instead of paying for real SMS
            log.info("📱 [SIMULATED SMS] Sent to {}: {}", formattedPhone, smsBody);
            
        } catch (Exception e) {
            log.error("❌ Failed to simulate SMS to {}: {}", user.getPhone(), e.getMessage());
        }
    }
}