package ma.ensi.hmc.modules.notifications.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.repository.NotificationPreferenceRepository;
import ma.ensi.hmc.modules.notifications.service.channel.NotificationSender;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationManager {

    private final List<NotificationSender> senders;
    private final NotificationPreferenceRepository preferenceRepository;

    public void dispatchNotification(User user, String title, String message, String type) {
        NotificationPreference prefs = preferenceRepository.findById(user.getId())
                .orElse(new NotificationPreference(user.getId(), user, true, true, false, false));

        senders.forEach(sender -> {
            if (sender.supports("IN_APP") && prefs.isInAppEnabled()) {
                sender.send(user, title, message, type);
            } 
            else if (sender.supports("EMAIL") && prefs.isEmailEnabled()) {
                sender.send(user, title, message, type);
            } 
            else if (sender.supports("SMS") && prefs.isSmsEnabled()) {
                sender.send(user, title, message, type);
            } 
            else if (sender.supports("WHATSAPP") && prefs.isWhatsappEnabled()) {
                sender.send(user, title, message, type);
            }
        });
    }
}