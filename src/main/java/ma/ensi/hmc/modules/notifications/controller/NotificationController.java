package ma.ensi.hmc.modules.notifications.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.notifications.dto.NotificationPreferenceDTO;
import ma.ensi.hmc.modules.notifications.model.Notification;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.repository.NotificationRepository;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import ma.ensi.hmc.modules.notifications.service.NotificationPreferenceService;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Manage notification preferences and test real-time alerts")
public class NotificationController {

    private final NotificationPreferenceService preferenceService;
    private final NotificationManager notificationManager;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    private User getCurrentUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Authenticated user not found in database"));
    }

    @Operation(summary = "Get current user's notification preferences")
    @GetMapping("/preferences")
    public ResponseEntity<SuccessResponse<NotificationPreference>> getPreferences(Authentication auth) {
        User currentUser = getCurrentUser(auth);
        NotificationPreference prefs = preferenceService.getPreferences(currentUser.getId());

        return ResponseEntity.ok(SuccessResponse.<NotificationPreference>builder()
                .status(200)
                .title("Success")
                .message("Notification preferences fetched successfully")
                .data(prefs)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Update current user's notification preferences")
    @PutMapping("/preferences")
    public ResponseEntity<SuccessResponse<NotificationPreference>> updatePreferences(
            @RequestBody NotificationPreferenceDTO dto,
            Authentication auth) {

        User currentUser = getCurrentUser(auth);
        NotificationPreference updated = preferenceService.updatePreferences(
                currentUser.getId(),
                dto.isSmsEnabled(),
                dto.isEmailEnabled(),
                dto.isWhatsappEnabled()
        );

        return ResponseEntity.ok(SuccessResponse.<NotificationPreference>builder()
                .status(200)
                .title("Success")
                .message("Preferences updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Test sending a notification to a specific user")
    @PostMapping("/test-send")
    public ResponseEntity<SuccessResponse<String>> testNotification(
            @RequestParam Long userId,
            @RequestParam String title,
            @RequestParam String message,
            @RequestParam String type,
            Authentication auth) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        notificationManager.dispatchNotification(user, title, message, type);

        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200)
                .title("Test Sent")
                .message("Notification dispatched successfully to user ID " + userId)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get all notifications for the current logged-in user")
    @GetMapping
    public ResponseEntity<SuccessResponse<List<Notification>>> getUserNotifications(Authentication auth) {
        User currentUser = getCurrentUser(auth);
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId());

        return ResponseEntity.ok(SuccessResponse.<List<Notification>>builder()
                .status(200)
                .title("Success")
                .message("Notifications fetched successfully")
                .data(notifications)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Mark a notification as read")
    @PutMapping("/{id}/read")
    public ResponseEntity<SuccessResponse<String>> markAsRead(@PathVariable Long id, Authentication auth) {
        User currentUser = getCurrentUser(auth);
        Notification notif = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        if (!notif.getUserId().equals(currentUser.getId())) {
            throw new ma.ensi.hmc.core.exception.ConflictException("You don't have permission to modify this notification");
        }

        notif.setRead(true);
        notificationRepository.save(notif);

        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200)
                .title("Success")
                .message("Notification marked as read")
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get unread notifications count for current user")
    @GetMapping("/unread-count")
    public ResponseEntity<SuccessResponse<Integer>> getUnreadCount(Authentication auth) {
        User currentUser = getCurrentUser(auth);
        int count = notificationRepository.findByUserIdAndIsReadFalse(currentUser.getId()).size();

        return ResponseEntity.ok(SuccessResponse.<Integer>builder()
                .status(200)
                .title("Success")
                .message("Unread count fetched")
                .data(count)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Mark all notifications as read for current user")
    @PutMapping("/read-all")
    public ResponseEntity<SuccessResponse<String>> markAllAsRead(Authentication auth) {
        User currentUser = getCurrentUser(auth);
        List<Notification> unreadNotifs = notificationRepository.findByUserIdAndIsReadFalse(currentUser.getId());
        unreadNotifs.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unreadNotifs);

        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200)
                .title("Success")
                .message("All notifications marked as read")
                .timestamp(LocalDateTime.now())
                .build());
    }
}