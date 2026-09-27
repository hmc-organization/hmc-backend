package ma.ensi.hmc.modules.doctorworkspace.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AllergyAddRequest {
    @NotBlank(message = "Allergy name is required")
    private String name;

    @NotBlank(message = "Severity is required")
    private String severity; // "MILD", "MODERATE", "SEVERE"
}
