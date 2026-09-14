package ma.ensi.hmc.modules.auth.dto;
import lombok.Data;

@Data
public class GoogleLoginRequest {
    private String idToken;
}