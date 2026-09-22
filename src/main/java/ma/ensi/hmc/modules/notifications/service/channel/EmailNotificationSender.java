package ma.ensi.hmc.modules.notifications.service.channel;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationSender implements NotificationSender {

    private final JavaMailSender mailSender;

    @Value("${app.cloudinary-logo-url:https://res.cloudinary.com/demo/image/upload/v1/hmc-logo.png}")
    private String logoUrl;

    @Value("${spring.mail.username:noreply@hmc.ma}")
    private String fromEmail;

    @Override
    public boolean supports(String channel) {
        return "EMAIL".equalsIgnoreCase(channel);
    }

    @Override
    public void send(User user, String title, String message, String type) {
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            // true = multipart message, UTF-8 = encoding
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(user.getEmail());
            helper.setSubject("HMC: " + title);

            String htmlContent = buildHtmlTemplate(user.getFirstName(), title, message, type);
            helper.setText(htmlContent, true); // true = isHtml

            mailSender.send(mimeMessage);
            log.info("📧 HTML EMAIL sent successfully to: {}", user.getEmail());
        } catch (MessagingException e) {
            log.error("❌ Failed to send HTML email to: {}", user.getEmail(), e);
        }
    }

    private String buildHtmlTemplate(String name, String title, String message, String type) {
        // Dynamic border and text color based on Notification Type
        String color = switch (type != null ? type.toUpperCase() : "INFO") {
            case "CRITICAL" -> "#ef4444"; // red-500
            case "SUCCESS" -> "#10b981";  // emerald-500
            case "WARNING" -> "#f59e0b";  // amber-500
            default -> "#0ea5e9";         // sky-500 (INFO)
        };

        return """
            <!DOCTYPE html>
            <html>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f8fafc; margin: 0; padding: 40px 20px;">
                <div style="max-w-600px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);">
                    
                    <!-- Header -->
                    <div style="background-color: #0f172a; padding: 30px 24px; text-align: center;">
                        <img src="%s" alt="HMC Logo" style="height: 48px; margin-bottom: 12px;">
                        <h2 style="color: #ffffff; margin: 0; font-size: 22px; font-weight: 600; letter-spacing: 0.5px;">Health Medical Connect</h2>
                    </div>
                    
                    <!-- Body -->
                    <div style="padding: 32px 24px;">
                        <h3 style="color: #1e293b; font-size: 18px; margin-top: 0; font-weight: 600;">Hello %s,</h3>
                        
                        <!-- Notification Card -->
                        <div style="border-left: 4px solid %s; background-color: #f1f5f9; padding: 20px; border-radius: 0 8px 8px 0; margin: 24px 0;">
                            <h4 style="color: %s; margin: 0 0 8px 0; font-size: 16px; font-weight: 700;">%s</h4>
                            <p style="color: #475569; margin: 0; font-size: 15px; line-height: 1.6;">%s</p>
                        </div>
                        
                        <p style="color: #64748b; font-size: 14px; line-height: 1.6; margin-bottom: 24px;">
                            Please log in to your HMC dashboard to view your complete records and perform any required actions.
                        </p>
                        
                        <div style="text-align: center;">
                            <a href="http://localhost:4200/login" style="display: inline-block; background-color: #0ea5e9; color: #ffffff; text-decoration: none; padding: 12px 28px; border-radius: 8px; font-weight: 600; font-size: 15px;">
                                Open Dashboard
                            </a>
                        </div>
                    </div>
                    
                    <!-- Footer -->
                    <div style="background-color: #f1f5f9; padding: 24px; text-align: center; border-top: 1px solid #e2e8f0;">
                        <p style="color: #94a3b8; font-size: 12px; margin: 0;">
                            This is an automated message from the HMC System.<br>
                            © 2026 VisionX. All rights reserved.
                        </p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(logoUrl, name, color, color, title, message);
    }
}