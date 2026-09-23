package ma.ensi.hmc.modules.patients.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientProfileDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String cin;
    private LocalDate dateOfBirth;
    private Integer age;
    private String gender;
    private String address;
    private String profileImageUrl;
}
