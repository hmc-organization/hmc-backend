package ma.ensi.hmc.modules.flowboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlowBoardCardDTO {
    private Long appointmentId;
    private Long patientId;
    private String patientName;
    private String reference;
    private Integer urgencyScore;
    private String priorityLevel;
    private Long doctorId;
    private String doctorName;
    private String stage;
    private String locationLabel;
    private String roomName;
    private String bedCode;
}
