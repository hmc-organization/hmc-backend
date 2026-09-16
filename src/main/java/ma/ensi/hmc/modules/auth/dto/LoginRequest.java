package ma.ensi.hmc.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Email or CIN is required")
    private String identifier;

    @NotBlank(message = "Password is required")
    private String password;
}