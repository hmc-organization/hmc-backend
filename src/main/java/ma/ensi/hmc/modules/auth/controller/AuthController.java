package ma.ensi.hmc.modules.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.auth.dto.*;
import ma.ensi.hmc.modules.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Registration, login and password reset")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register a new user")
    @PostMapping("/register")
    public ResponseEntity<SuccessResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse tokenResponse = authService.register(request);

        SuccessResponse<AuthResponse> response = SuccessResponse.<AuthResponse>builder()
                .status(HttpStatus.OK.value())
                .title("Success")
                .message("User registered successfully")
                .data(tokenResponse)
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Log in and receive a JWT")
    @PostMapping("/login")
    public ResponseEntity<SuccessResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse tokenResponse = authService.login(request);

        SuccessResponse<AuthResponse> response = SuccessResponse.<AuthResponse>builder()
                .status(HttpStatus.OK.value())
                .title("Success")
                .message("Login successful")
                .data(tokenResponse)
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Request a password reset link by email")
    @PostMapping("/forgot-password")
    public ResponseEntity<SuccessResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.getEmail());

        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .title("Success")
                .message("Password reset link sent to your email!")
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Reset password using a reset token")
    @PostMapping("/reset-password")
    public ResponseEntity<SuccessResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.getToken(), request.getNewPassword());

        SuccessResponse<Void> response = SuccessResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .title("Success")
                .message("Password has been reset successfully!")
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Log in with Google")
    @PostMapping("/google")
    public ResponseEntity<SuccessResponse<AuthResponse>> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        return ResponseEntity.ok(SuccessResponse.<AuthResponse>builder()
                .status(200).title("Success").message("Google Login successful")
                .data(authService.googleLogin(request)).build());
    }

    @Operation(summary = "Complete profile for new Google users")
    @PostMapping("/complete-profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SuccessResponse<AuthResponse>> completeProfile(
            @Valid @RequestBody CompleteProfileRequest request,
            Principal principal) {

        return ResponseEntity.ok(SuccessResponse.<AuthResponse>builder()
                .status(200).title("Success").message("Profile completed successfully!")
                .data(authService.completeProfile(request, principal.getName())).build());
    }

    @Operation(summary = "Verify 2FA code")
    @PostMapping("/verify-2fa")
    public ResponseEntity<SuccessResponse<AuthResponse>> verify2FA(@Valid @RequestBody Verify2FaRequest request) {
        AuthResponse tokenResponse = authService.verify2FA(request);
        return ResponseEntity.ok(SuccessResponse.<AuthResponse>builder()
                .status(HttpStatus.OK.value())
                .title("Success")
                .message("2FA Verified successfully")
                .data(tokenResponse)
                .timestamp(LocalDateTime.now())
                .build());
    }
}