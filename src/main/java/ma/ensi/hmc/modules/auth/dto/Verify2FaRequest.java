package ma.ensi.hmc.modules.auth.dto;
import lombok.Data;

@Data
public class Verify2FaRequest {
    private Long userId;
    private String code;
}