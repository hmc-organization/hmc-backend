package ma.ensi.hmc.modules.prescriptions.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrescriptionResponseDTO {
    private Long id;
    private Long patientId;
    private String patientName;
    private String patientCin;
    private String medication;
    private String dosage;
    private String duration;
    private String instructions;
    private String prescribedBy;
    private String prescribedByGrade;
    private String status;
    private LocalDateTime createdAt;
}
