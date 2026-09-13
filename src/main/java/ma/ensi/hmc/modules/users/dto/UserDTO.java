package ma.ensi.hmc.modules.users.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    // Common Fields
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String role;
    private String status;
    private String password;
    private String lastAccess;

    // --- ZEDNA HADO HNA ---
    private String profileImageUrl;
    private boolean is2FaEnabled;

    // Doctor Specific Fields
    private String specialty;
    private String licenseNumber;
    private Long departmentId;
    private String grade;

    // Patient Specific Fields
    private String cin;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;
}