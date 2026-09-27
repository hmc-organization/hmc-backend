package ma.ensi.hmc.modules.prescriptions.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PrescriptionCreateRequest {
    @NotNull(message = "patientId is required")
    private Long patientId;

    @NotBlank(message = "medication is required")
    private String medication;

    @NotBlank(message = "dosage is required")
    private String dosage;

    private String duration;

    private String instructions;
}
