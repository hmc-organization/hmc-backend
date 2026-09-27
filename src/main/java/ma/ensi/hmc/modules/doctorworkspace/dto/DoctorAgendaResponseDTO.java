package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorAgendaResponseDTO {
    private DoctorAgendaStatsDTO stats;
    private List<DoctorAgendaAppointmentDTO> appointments;
}
