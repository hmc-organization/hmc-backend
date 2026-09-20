package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomCreateRequest {
    private Long departmentId;
    private String roomType;
    private String name;
    private Long headDoctorId;
    private Integer capacite;
    private String notes;
    private String status;
}
