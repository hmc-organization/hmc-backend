package ma.ensi.hmc.modules.auth.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import ma.ensi.hmc.modules.users.model.Gender;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.Status;
import java.time.LocalDate;

@Data
public class RegisterRequest {
    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name is too long")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "First name contains invalid characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name is too long")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "Last name contains invalid characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    private String password;

    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Invalid phone number format")
    private String phone;

    @NotNull(message = "Role is required")
    private Role role;

    @NotNull(message = "Status is required")
    private Status status;

    @Pattern(regexp = "^[A-Z0-9]{5,10}$", message = "Invalid CIN format")
    private String cin;

    private LocalDate dateOfBirth;
    private Gender gender;

    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]*$", message = "Specialty contains invalid characters")
    private String specialty;

    @Pattern(regexp = "^[A-Z0-9-]*$", message = "Invalid License Number format")
    private String licenseNumber;
}