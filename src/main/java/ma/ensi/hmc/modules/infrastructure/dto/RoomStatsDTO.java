package ma.ensi.hmc.modules.infrastructure.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomStatsDTO {
    private long totalRooms;
    private long urgencyRooms;
    private long consultationRooms;
    private long totalBeds;
    private long availableBeds;
}
