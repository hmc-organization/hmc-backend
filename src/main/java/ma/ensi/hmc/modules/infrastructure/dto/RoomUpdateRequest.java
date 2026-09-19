package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.Data;

@Data
public class RoomUpdateRequest {
    private String notes;
    private String status;
    private Long headDoctorId;
    private Integer capacite;
}
