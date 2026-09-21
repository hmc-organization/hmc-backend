package ma.ensi.hmc.modules.notifications.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.repository.NotificationPreferenceRepository;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public NotificationPreference getPreferences(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        return preferenceRepository.findById(userId)
                .orElseGet(() -> {
                    NotificationPreference newPrefs = NotificationPreference.builder()
                            .userId(userId)
                            .user(user)
                            .inAppEnabled(true)
                            .smsEnabled(true)
                            .emailEnabled(false)
                            .whatsappEnabled(false)
                            .build();
                    return preferenceRepository.save(newPrefs);
                });
    }

    public NotificationPreference updatePreferences(Long userId, boolean sms, boolean email, boolean wa) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        if (email && (user.getEmail() == null || user.getEmail().trim().isEmpty())) {
            throw new ConflictException("You must add an email address to your profile information before enabling Email notifications.");
        }

        if ((sms || wa) && (user.getPhone() == null || user.getPhone().trim().isEmpty())) {
            throw new ConflictException("You must add a phone number to your profile information before enabling SMS or WhatsApp notifications.");
        }

        NotificationPreference prefs = getPreferences(userId);
        prefs.setSmsEnabled(sms);
        prefs.setEmailEnabled(email);
        prefs.setWhatsappEnabled(wa);
        prefs.setInAppEnabled(true);

        return preferenceRepository.save(prefs);
    }
}