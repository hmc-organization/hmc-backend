package ma.ensi.hmc.modules.appointments.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailableDoctorDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String specialty;
    private String grade;
    private Long departmentId;
    private String departmentName;
}
