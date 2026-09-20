package ma.ensi.hmc.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CompleteProfileRequest {
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String newPassword;

    @NotBlank(message = "CIN is required")
    @Pattern(regexp = "^[A-Z0-9]{5,10}$", message = "Invalid CIN format")
    private String cin;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{9,15}$", message = "Invalid phone number format")
    private String phone;

    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    private String gender;
}