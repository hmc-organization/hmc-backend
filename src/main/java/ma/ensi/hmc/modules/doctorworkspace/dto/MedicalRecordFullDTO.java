package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensi.hmc.modules.prescriptions.dto.PrescriptionResponseDTO;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MedicalRecordFullDTO {
    private WorkspacePatientDTO patient;
    private List<AllergyDTO> allergies;
    private VitalsDTO vitals;
    private String clinicalNotes;
    private List<VisitHistoryItemDTO> visitHistory;
    private List<PrescriptionResponseDTO> prescriptions;
    private List<DocumentDTO> documents;
}
