// File: InAppNotificationSender.java
package ma.ensi.hmc.modules.notifications.service.channel;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.notifications.model.Notification;
import ma.ensi.hmc.modules.notifications.repository.NotificationRepository;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class InAppNotificationSender implements NotificationSender {

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationRepository notificationRepository;

    @Override
    public boolean supports(String channel) {
        return "IN_APP".equalsIgnoreCase(channel);
    }

    @Override
    public void send(User user, String title, String message, String type) {
        // 1. Save to database
        Notification notif = Notification.builder()
                .userId(user.getId())
                .title(title)
                .message(message)
                .type(type)
                .isRead(false)
                .createdAt(LocalDateTime.now())
                .build();
        notif = notificationRepository.save(notif);

        // 2. Send via WebSocket dynamically to the specific user
        messagingTemplate.convertAndSendToUser(
                user.getId().toString(),
                "/queue/notifications",
                notif
        );
    }
}