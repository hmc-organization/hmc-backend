package ma.ensi.hmc.modules.notifications.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.notifications.dto.NotificationPreferenceDTO;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import ma.ensi.hmc.modules.notifications.service.NotificationPreferenceService;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Manage notification preferences and test real-time alerts")
public class NotificationController {

    private final NotificationPreferenceService preferenceService;
    private final NotificationManager notificationManager;
    private final UserRepository userRepository;

    /**
     * Helper method to get current logged in User ID.
     * TODO: Replace this with actual logic to extract ID from the JWT Authentication object.
     * For now, it returns ID 6 (Youssef Alaoui - Patient from your seed data) for testing.
     */
    private Long getCurrentUserId(Authentication authentication) {
        return 6L; 
    }

    @Operation(summary = "Get current user's notification preferences")
    @GetMapping("/preferences")
    public ResponseEntity<SuccessResponse<NotificationPreference>> getPreferences(Authentication auth) {
        NotificationPreference prefs = preferenceService.getPreferences(getCurrentUserId(auth));
        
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
            
        NotificationPreference updated = preferenceService.updatePreferences(
                getCurrentUserId(auth), 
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

    @Operation(summary = "Test sending a notification to a specific user (Triggers WebSockets & Emails)")
    @PostMapping("/test-send")
    public ResponseEntity<SuccessResponse<String>> testNotification(
            @RequestParam Long userId,
            @RequestParam String title,
            @RequestParam String message,
            @RequestParam String type, // e.g., "CRITICAL", "INFO", "SUCCESS"
            Authentication auth) {
        
        // 1. Fetch User from DB
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        // 2. Dispatch Notification (The Manager will use WebSockets, Email, etc., based on preferences)
        notificationManager.dispatchNotification(user, title, message, type);

        return ResponseEntity.ok(SuccessResponse.<String>builder()
                .status(200)
                .title("Test Sent")
                .message("Notification dispatched successfully to user ID " + userId)
                .timestamp(LocalDateTime.now())
                .build());
    }
}