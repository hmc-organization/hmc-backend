package ma.ensi.hmc.modules.flowboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlowBoardResponseDTO {
    private long recoveryZoneOccupied;
    private long recoveryZoneTotal;
    private List<FlowBoardCardDTO> cards;
}
