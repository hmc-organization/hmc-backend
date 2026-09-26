package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageQueueItemDTO {
    private Long appointmentId;
    private Long patientId;
    private String patientName;
    private String reference;
    private String departmentName;
    private String symptoms;
    private LocalDateTime waitingSince;
}
