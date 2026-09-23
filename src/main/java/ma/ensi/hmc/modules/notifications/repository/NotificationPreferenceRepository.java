package ma.ensi.hmc.modules.notifications.repository;

import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {
}