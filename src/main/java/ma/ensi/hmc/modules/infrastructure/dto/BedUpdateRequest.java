package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.Data;

@Data
public class BedUpdateRequest {
    private String bedCode;
    private String status;
}
