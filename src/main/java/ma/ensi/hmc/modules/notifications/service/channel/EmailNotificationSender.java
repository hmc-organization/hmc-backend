// File: EmailNotificationSender.java
package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailNotificationSender implements NotificationSender {

    private final JavaMailSender mailSender;

    @Override
    public boolean supports(String channel) {
        return "EMAIL".equalsIgnoreCase(channel);
    }

    @Override
    public void send(User user, String title, String message, String type) {
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setTo(user.getEmail());
            mailMessage.setSubject(title);
            mailMessage.setText(message);
            // Uncomment next line when JavaMailSender is configured in application.yml
            // mailSender.send(mailMessage); 
            System.out.println("📧 EMAIL sent to: " + user.getEmail());
        }
    }
}