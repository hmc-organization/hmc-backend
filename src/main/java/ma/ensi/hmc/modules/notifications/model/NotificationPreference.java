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
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false)
    private User user;

    @Builder.Default
    @Column(name = "in_app_enabled")
    private boolean inAppEnabled = true;

    @Builder.Default
    @Column(name = "sms_enabled")
    private boolean smsEnabled = true;

    @Builder.Default
    @Column(name = "email_enabled")
    private boolean emailEnabled = false;

    @Builder.Default
    @Column(name = "whatsapp_enabled")
    private boolean whatsappEnabled = false;
}