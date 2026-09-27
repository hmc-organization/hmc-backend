package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorAgendaStatsDTO {
    private long appointmentsToday;
    private long completedToday;
    private long waitingCount;
    private Double avgConsultMinutes;
    private Long nextPatientId;
    private String nextPatientName;
    private String nextPatientTime;
}
