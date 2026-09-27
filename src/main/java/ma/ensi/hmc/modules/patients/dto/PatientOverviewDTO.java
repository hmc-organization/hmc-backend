package ma.ensi.hmc.modules.patients.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.MonthlyVisitDTO;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientOverviewDTO {
    private PatientProfileDTO profile;
    private AppointmentResponseDTO nextAppointment;
    private List<MonthlyVisitDTO> visitsLast12Months;
    private int totalVisits;
    private List<AppointmentResponseDTO> recentActivity;
}
