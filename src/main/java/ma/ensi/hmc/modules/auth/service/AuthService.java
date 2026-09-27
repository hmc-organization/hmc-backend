package ma.ensi.hmc.modules.auth.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import ma.ensi.hmc.modules.auth.dto.*;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.Status;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ma.ensi.hmc.core.security.JwtService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;

import com.warrenstrange.googleauth.GoogleAuthenticator;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.google-client-id}")
    private String googleClientId;

    @Value("${app.cloudinary-logo-url}")
    private String cloudinaryLogoUrl;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lockout-duration-hours:1}")
    private int lockoutDurationHours;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public AuthResponse register(RegisterRequest request) {
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new RuntimeException("Email is already in use!");
            }
        }
        if (request.getPhone() != null && userRepository.existsByPhone(request.getPhone())) {
            throw new RuntimeException("Phone number is already in use!");
        }
        if (request.getCin() != null && patientRepository.existsByCin(request.getCin())) {
            throw new RuntimeException("CIN is already in use!");
        }

        Patient patient = new Patient();
        patient.setFirstName(request.getFirstName());
        patient.setLastName(request.getLastName());
        patient.setEmail(request.getEmail() != null && !request.getEmail().trim().isEmpty() ? request.getEmail() : null);
        patient.setPhone(request.getPhone());
        patient.setPassword(passwordEncoder.encode(request.getPassword()));

        patient.setRole(request.getRole() != null ? request.getRole() : Role.PATIENT);
        patient.setStatus(request.getStatus() != null ? request.getStatus() : Status.ACTIVE);

        patient.setCin(request.getCin());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setAuthProvider("LOCAL");
        patient.setIs2faEnabled(false);

        Patient savedPatient = patientRepository.save(patient);
        return AuthResponse.builder().token(jwtService.generateToken(savedPatient)).build();
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, RuntimeException.class})
    public AuthResponse login(LoginRequest request) {
        String identifier = request.getIdentifier().trim();
        User user = null;

        if (identifier.contains("@")) {
            user = userRepository.findByEmail(identifier).orElse(null);
        } else {
            Patient patient = patientRepository.findByCin(identifier).orElse(null);
            if (patient != null) {
                user = userRepository.findById(patient.getId()).orElse(null);
            }
        }

        if (user == null || user.getStatus() != Status.ACTIVE) {
            if (!identifier.contains("@")) {
                throw new BadCredentialsException("Invalid CIN. Note: Staff members must use their Email to log in.");
            }
            throw new BadCredentialsException("Invalid Email or Password.");
        }

        if (user.getAccountLockedUntil() != null) {
            if (user.getAccountLockedUntil().isAfter(LocalDateTime.now())) {
                throw new RuntimeException("Account is locked due to multiple failed login attempts. Please try again after " + lockoutDurationHours + " hour(s).");
            } else {
                user.setFailedLoginAttempts(0);
                user.setAccountLockedUntil(null);
                userRepository.save(user);
            }
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);

            if (attempts >= maxFailedAttempts) {
                user.setAccountLockedUntil(LocalDateTime.now().plusHours(lockoutDurationHours));
                userRepository.save(user);
                throw new RuntimeException("Account locked due to " + maxFailedAttempts + " failed login attempts. Try again in " + lockoutDurationHours + " hour(s).");
            }
            userRepository.save(user);
            throw new BadCredentialsException("Bad credentials. Attempt " + attempts + " of " + maxFailedAttempts + ".");
        }

        user.setFailedLoginAttempts(0);
        user.setAccountLockedUntil(null);
        userRepository.save(user);

        if (user.getIs2faEnabled() != null && user.getIs2faEnabled()) {
            return AuthResponse.builder().is2FaRequired(true).userId(user.getId()).token(null).build();
        }

        return AuthResponse.builder().token(jwtService.generateToken(user)).is2FaRequired(false).build();
    }

    @Transactional(noRollbackFor = {RuntimeException.class})
    public AuthResponse verify2FA(Verify2FaRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getTwoFactorSecret() == null) {
            throw new RuntimeException("2FA is not configured for this account.");
        }

        if (user.getAccountLockedUntil() != null && user.getAccountLockedUntil().isAfter(LocalDateTime.now())) {
            throw new RuntimeException("Account is locked. Please try again after " + lockoutDurationHours + " hour(s).");
        }

        try {
            int verificationCode = Integer.parseInt(request.getCode().trim());
            GoogleAuthenticator gAuth = new GoogleAuthenticator();
            boolean isCodeValid = gAuth.authorize(user.getTwoFactorSecret(), verificationCode);

            if (!isCodeValid) {
                int attempts = user.getFailedLoginAttempts() + 1;
                user.setFailedLoginAttempts(attempts);

                if (attempts >= maxFailedAttempts) {
                    user.setAccountLockedUntil(LocalDateTime.now().plusHours(lockoutDurationHours));
                    userRepository.save(user);
                    throw new RuntimeException("Account locked due to " + maxFailedAttempts + " failed 2FA attempts. Try again in " + lockoutDurationHours + " hour(s).");
                }
                userRepository.save(user);
                throw new RuntimeException("Invalid verification code. Attempt " + attempts + " of " + maxFailedAttempts + ".");
            }

            user.setFailedLoginAttempts(0);
            user.setAccountLockedUntil(null);
            userRepository.save(user);

            return AuthResponse.builder().token(jwtService.generateToken(user)).is2FaRequired(false).build();

        } catch (NumberFormatException e) {
            throw new RuntimeException("Verification code must contain numbers only.");
        }
    }

    public AuthResponse googleLogin(GoogleLoginRequest request) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), new GsonFactory())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(request.getIdToken());
            if (idToken == null) throw new RuntimeException("Invalid Google token");

            GoogleIdToken.Payload payload = idToken.getPayload();
            String email = payload.getEmail();

            User user = userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = new User();
                newUser.setEmail(email);
                newUser.setFirstName((String) payload.get("given_name"));
                newUser.setLastName((String) payload.get("family_name"));
                newUser.setAuthProvider("GOOGLE");
                newUser.setProfileImageUrl(null);
                newUser.setRole(Role.PATIENT);
                newUser.setStatus(Status.ACTIVE);
                newUser.setIs2faEnabled(false);
                return userRepository.save(newUser);
            });

            return AuthResponse.builder().token(jwtService.generateToken(user)).build();
        } catch (Exception e) {
            throw new RuntimeException("Google authentication failed", e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public AuthResponse completeProfile(CompleteProfileRequest request, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (patientRepository.existsByCin(request.getCin())) {
            throw new RuntimeException("CIN is already in use!");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPhone(request.getPhone());
        userRepository.save(user);

        patientRepository.insertPatientProfile(
                user.getId(), request.getCin(), request.getDateOfBirth(), String.valueOf(request.getGender())
        );

        return AuthResponse.builder().token(jwtService.generateToken(user)).build();
    }

    public void forgotPassword(String email) {
        java.util.Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            return;
        }

        User user = userOptional.get();

        String resetToken = UUID.randomUUID().toString();
        user.setResetPasswordToken(resetToken);
        user.setTokenExpirationDate(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        String resetLink = frontendUrl + "/reset-password?token=" + resetToken;

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(user.getEmail());
            helper.setSubject("HMC - Password Reset Request");
            helper.setText(buildEmailContent(user.getFirstName(), resetLink), true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email.");
        }
    }

    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findAll().stream()
                .filter(u -> token.equals(u.getResetPasswordToken()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset token!"));

        if (user.getTokenExpirationDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Reset token has expired!");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setTokenExpirationDate(null);
        userRepository.save(user);
    }

    private String buildEmailContent(String firstName, String resetLink) {
        return "<!DOCTYPE html>"
                + "<html>"
                + "<head><meta charset=\"UTF-8\"></head>"
                + "<body style=\"margin: 0; padding: 0; background-color: #f8fafc; font-family: 'Segoe UI', Arial, sans-serif;\">"
                + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color: #f8fafc; padding: 40px 20px;\">"
                + "<tr><td align=\"center\">"
                + "<table width=\"600\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color: #ffffff; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.05);\">"
                + "<tr><td style=\"padding: 40px 20px; text-align: center; background-color: #0ea5e9;\">"
                + "<div style=\"display: inline-block; background-color: #ffffff; padding: 10px; border-radius: 20px; margin-bottom: 16px; line-height: 0;\">"
                + "<img src=\"" + cloudinaryLogoUrl + "\" alt=\"HMC Logo\" width=\"50\" height=\"50\" style=\"display: block; border-radius: 10px; border: 0;\" />"
                + "</div>"
                + "<h1 style=\"color: #ffffff; margin: 0; font-size: 26px; letter-spacing: -0.5px;\">Password Reset Request</h1>"
                + "</td></tr>"
                + "<tr><td style=\"padding: 40px; color: #334155; font-size: 16px; line-height: 1.6; text-align: left;\">"
                + "<p style=\"margin-top: 0;\">Hello <strong>" + firstName + "</strong>,</p>"
                + "<p>We received a request to reset your password for your <strong>Health Medical Connect</strong> account. If you didn't make this request, you can safely ignore this email.</p>"
                + "<p style=\"text-align: center; margin: 35px 0;\">"
                + "<a href=\"" + resetLink + "\" style=\"background-color: #0ea5e9; color: #ffffff; text-decoration: none; padding: 14px 32px; border-radius: 8px; font-weight: bold; display: inline-block; box-shadow: 0 2px 4px rgba(14, 165, 233, 0.3);\">Reset My Password</a>"
                + "</p>"
                + "<p style=\"color: #64748b; font-size: 14px;\">Please note that this secure link will expire in <strong>15 minutes</strong>.</p>"
                + "<p style=\"margin-top: 30px; margin-bottom: 0;\">Best regards,<br><strong style=\"color: #0ea5e9;\">Health Medical Connect Team</strong></p>"
                + "</td></tr>"
                + "<tr><td style=\"padding: 24px; background-color: #f1f5f9; text-align: center; color: #94a3b8; font-size: 13px;\">"
                + "&copy; 2026 Health Medical Connect - University Hospital.<br>All rights reserved."
                + "</td></tr>"
                + "</table>"
                + "</td></tr>"
                + "</table>"
                + "</body>"
                + "</html>";
    }
}