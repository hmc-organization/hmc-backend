package ma.ensi.hmc.modules.doctorworkspace.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TriageAssessRequest {
    @NotNull(message = "urgencyScore is required")
    @Min(value = 0, message = "urgencyScore must be between 0 and 100")
    @Max(value = 100, message = "urgencyScore must be between 0 and 100")
    private Integer urgencyScore;

    @NotBlank(message = "priorityLevel is required")
    private String priorityLevel; // "Critical" / "Urgent" / "Standard"
}
