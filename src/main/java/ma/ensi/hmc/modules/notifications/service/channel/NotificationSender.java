package ma.ensi.hmc.modules.notifications.service.channel;

import ma.ensi.hmc.modules.users.model.User;

public interface NotificationSender {
    void send(User user, String title, String message, String type);
    boolean supports(String channel);
}