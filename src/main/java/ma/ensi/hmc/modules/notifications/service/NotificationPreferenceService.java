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
                .orElseGet(() -> preferenceRepository.save(new NotificationPreference(userId, user, true, true, false, false)));
    }

    public NotificationPreference updatePreferences(Long userId, boolean sms, boolean email, boolean wa) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        // 🚨 HADA HOUWA L-CHECK LI BGHITI: Ila bgha Email w howa ma 3ndosh
        if (email && (user.getEmail() == null || user.getEmail().trim().isEmpty())) {
            throw new ConflictException("You must add an email address to your profile to enable Email notifications.");
        }
        
        // Check for phone number for SMS/WA
        if ((sms || wa) && (user.getPhone() == null || user.getPhone().trim().isEmpty())) {
            throw new ConflictException("You must add a phone number to your profile to enable SMS or WhatsApp notifications.");
        }

        NotificationPreference prefs = getPreferences(userId);
        prefs.setSmsEnabled(sms);
        prefs.setEmailEnabled(email);
        prefs.setWhatsappEnabled(wa);
        // In-App is always true, no need to update it

        return preferenceRepository.save(prefs);
    }
}