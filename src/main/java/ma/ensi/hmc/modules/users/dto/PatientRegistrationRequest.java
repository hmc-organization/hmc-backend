package ma.ensi.hmc.modules.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PatientRegistrationRequest {
    @NotBlank(message = "First name is required")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "First name contains invalid characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Pattern(regexp = "^[a-zA-ZÀ-ÿ\\s'-]+$", message = "Last name contains invalid characters")
    private String lastName;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Invalid phone number format")
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "CIN is required")
    @Pattern(regexp = "^[A-Z0-9]{5,10}$", message = "Invalid CIN format")
    private String cin;

    @NotNull(message = "Date of birth is required")
    private LocalDate dateOfBirth;
    private String gender;

    @Pattern(regexp = "^[^<>]*$", message = "Address contains invalid characters")
    private String address;
}