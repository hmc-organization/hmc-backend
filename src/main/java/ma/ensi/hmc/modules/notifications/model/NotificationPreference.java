package ma.ensi.hmc.modules.notifications.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.users.model.User;

@Entity
@Table(name = "notification_preferences")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class NotificationPreference {
    @Id
    private Long userId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    private boolean inAppEnabled = true;
    private boolean smsEnabled = true;
    private boolean emailEnabled = false;
    private boolean whatsappEnabled = false;
}