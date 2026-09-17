package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomResponseDTO {
    private Long id;
    private Long departmentId;
    private String departmentName;
    private String roomCode;
    private String roomType;
    private String name;
    private Integer capacite;
    private Long headDoctorId;
    private String headDoctorName;
    private String status;
    private String notes;
    private BedsSummaryDTO bedsSummary;
}
