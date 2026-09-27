package ma.ensi.hmc.modules.appointments.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UrgentAppointmentRequest {
    private Long departmentId;
    private String enteredSymptoms;
    private String visitReason;
    private boolean emergencyEnRoute;
}