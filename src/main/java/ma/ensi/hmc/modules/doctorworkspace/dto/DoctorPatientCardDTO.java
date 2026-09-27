package ma.ensi.hmc.modules.doctorworkspace.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorPatientCardDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String cin;
    private Integer age;
    private LocalDate lastSeenDate;
    private String lastReason;
    private String bloodPressure;
    private Integer heartRate;
    private Double weight;
}
