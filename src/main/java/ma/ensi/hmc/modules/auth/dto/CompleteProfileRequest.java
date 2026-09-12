package ma.ensi.hmc.modules.auth.dto;
import lombok.Data;
import java.time.LocalDate;

@Data
public class CompleteProfileRequest {
    private String newPassword;
    private String cin;
    private String phone;
    private LocalDate dateOfBirth;
    private String gender;
}