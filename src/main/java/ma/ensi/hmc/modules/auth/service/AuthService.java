package ma.ensi.hmc.modules.auth.service;

import ma.ensi.hmc.modules.auth.dto.LoginRequest;
import ma.ensi.hmc.modules.auth.dto.RegisterRequest;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.Status;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ma.ensi.hmc.modules.auth.dto.AuthResponse;
import ma.ensi.hmc.core.security.JwtService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email is already in use!");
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
        patient.setEmail(request.getEmail());
        patient.setPhone(request.getPhone());
        patient.setPassword(passwordEncoder.encode(request.getPassword()));
        patient.setRole(Role.PATIENT);
        patient.setStatus(Status.ACTIVE);
        patient.setCin(request.getCin());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());

        Patient savedPatient = patientRepository.save(patient);

        String jwtToken = jwtService.generateToken(savedPatient);
        return AuthResponse.builder()
                .token(jwtToken)
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password!"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email or password!");
        }

        String jwtToken = jwtService.generateToken(user);
        return AuthResponse.builder()
                .token(jwtToken)
                .build();
    }

    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Email not found in our database!"));

        String resetToken = UUID.randomUUID().toString();
        user.setResetPasswordToken(resetToken);
        user.setTokenExpirationDate(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        String resetLink = "http://localhost:4200/reset-password?token=" + resetToken;

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(user.getEmail());
            helper.setSubject("HMC - Password Reset Request");

            String htmlContent = buildEmailContent(user.getFirstName(), resetLink);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email. Please try again later.");
        }
    }

    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findAll().stream()
                .filter(u -> token.equals(u.getResetPasswordToken()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset token!"));

        if (user.getTokenExpirationDate().isBefore(java.time.LocalDateTime.now())) {
            throw new RuntimeException("Reset token has expired!");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setTokenExpirationDate(null);

        userRepository.save(user);
    }

    private String buildEmailContent(String firstName, String resetLink) {
        String logoUrl = "https://github.com/user-attachments/assets/f23c231d-6b4b-4eaf-a3e7-94fb1cdbc253";

        return "<!DOCTYPE html>"
                + "<html>"
                + "<head><meta charset=\"UTF-8\"></head>"
                + "<body style=\"margin: 0; padding: 0; background-color: #f8fafc; font-family: 'Segoe UI', Arial, sans-serif;\">"
                + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color: #f8fafc; padding: 40px 20px;\">"
                + "<tr><td align=\"center\">"

                // Main Card
                + "<table width=\"600\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color: #ffffff; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.05);\">"

                // Header with Logo
                + "<tr><td style=\"padding: 40px 20px; text-align: center; background-color: #0ea5e9;\">"
                + "<div style=\"display: inline-block; background-color: #ffffff; padding: 10px; border-radius: 20px; margin-bottom: 16px; line-height: 0;\">"
                + "<img src=\"" + logoUrl + "\" alt=\"HMC Logo\" width=\"50\" height=\"50\" style=\"display: block; border-radius: 10px; border: 0;\" />"
                + "</div>"
                + "<h1 style=\"color: #ffffff; margin: 0; font-size: 26px; letter-spacing: -0.5px;\">Password Reset Request</h1>"
                + "</td></tr>"

                // Body Content
                + "<tr><td style=\"padding: 40px; color: #334155; font-size: 16px; line-height: 1.6; text-align: left;\">"
                + "<p style=\"margin-top: 0;\">Hello <strong>" + firstName + "</strong>,</p>"
                + "<p>We received a request to reset your password for your <strong>Health Medical Connect</strong> account. If you didn't make this request, you can safely ignore this email.</p>"

                // The Button
                + "<p style=\"text-align: center; margin: 35px 0;\">"
                + "<a href=\"" + resetLink + "\" style=\"background-color: #0ea5e9; color: #ffffff; text-decoration: none; padding: 14px 32px; border-radius: 8px; font-weight: bold; display: inline-block; box-shadow: 0 2px 4px rgba(14, 165, 233, 0.3);\">Reset My Password</a>"
                + "</p>"

                + "<p style=\"color: #64748b; font-size: 14px;\">Please note that this secure link will expire in <strong>15 minutes</strong>.</p>"
                + "<p style=\"margin-top: 30px; margin-bottom: 0;\">Best regards,<br><strong style=\"color: #0ea5e9;\">Health Medical Connect Team</strong></p>"
                + "</td></tr>"

                // Footer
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