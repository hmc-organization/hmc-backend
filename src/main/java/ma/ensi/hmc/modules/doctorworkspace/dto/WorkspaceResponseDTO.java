package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkspaceResponseDTO {
    private Long appointmentId;
    private String reference;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String type;
    private String status;
    private String reason;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;

    private WorkspacePatientDTO patient;
    private LocalDate lastVisitDate;

    private List<AllergyDTO> allergies;
    private VitalsDTO vitals;
    private String clinicalNotes;
}
