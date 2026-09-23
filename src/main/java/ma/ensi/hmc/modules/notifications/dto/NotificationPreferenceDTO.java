package ma.ensi.hmc.modules.notifications.dto;

import lombok.Data;

@Data
public class NotificationPreferenceDTO {
    private boolean smsEnabled;
    private boolean emailEnabled;
    private boolean whatsappEnabled;
}