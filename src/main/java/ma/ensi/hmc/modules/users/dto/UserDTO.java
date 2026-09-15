package ma.ensi.hmc.modules.users.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    // Common Fields
    private Long id;

    @NotBlank(message = "First name is required")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "First name contains invalid characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "Last name contains invalid characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Invalid phone number format")
    private String phone;

    private String role;
    private String status;
    private String password;
    private String lastAccess;

    private String profileImageUrl;
    private Boolean is2FaEnabled;

    // Doctor Specific Fields
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]*$", message = "Specialty contains invalid characters")
    private String specialty;

    @Pattern(regexp = "^[A-Z0-9-]*$", message = "Invalid License Number format")
    private String licenseNumber;

    private Long departmentId;
    private String grade;

    // Patient Specific Fields
    @Pattern(regexp = "^[A-Z0-9]{5,10}$", message = "Invalid CIN format")
    private String cin;

    private LocalDate dateOfBirth;
    private String gender;

    @Pattern(regexp = "^[^<>]*$", message = "Address contains invalid characters (HTML tags are not allowed)")
    private String address;

    private String token;
}