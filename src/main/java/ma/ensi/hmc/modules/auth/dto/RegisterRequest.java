package ma.ensi.hmc.modules.auth.dto;

import lombok.Data;
import ma.ensi.hmc.modules.users.model.Gender;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.Status;
import java.time.LocalDate;

@Data
public class RegisterRequest {
    // User fields
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String phone;
    private Role role;
    private Status status;

    // Patient fields
    private String cin;
    private LocalDate dateOfBirth;
    private Gender gender;

    // Doctor fields
    private String specialty;
    private String licenseNumber;
}